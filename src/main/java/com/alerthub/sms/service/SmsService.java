package com.alerthub.sms.service;

import com.alerthub.sms.client.LoggerClient;
import com.alerthub.sms.dto.LogRequest;
import com.alerthub.sms.dto.SmsJobPayload;
import com.alerthub.sms.entity.SmsMessage;
import com.alerthub.sms.enums.SmsStatus;
import com.alerthub.sms.gateway.TwilioGateway;
import com.alerthub.sms.repository.SmsMessageRepository;
import com.twilio.exception.ApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class SmsService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+[1-9]\\d{6,14}$");
    private static final int MAX_MESSAGE_LENGTH = 1600;

    private final SmsMessageRepository repository;
    private final TwilioGateway twilioGateway;
    private final LoggerClient loggerClient;

    public SmsMessage processSms(SmsJobPayload payload) {
        SmsMessage smsMessage = SmsMessage.builder()
                .to(payload.getTo())
                .message(payload.getMessage())
                .actionId(payload.getActionId())
                .correlationId(payload.getCorrelationId())
                .receivedAt(LocalDateTime.now())
                .status(SmsStatus.RECEIVED)
                .build();
        smsMessage = repository.save(smsMessage);

        String validationError = validate(payload);
        if (validationError != null) {
            smsMessage.setStatus(SmsStatus.VALIDATION_FAILED);
            smsMessage.setValidationError(validationError);
            smsMessage = repository.save(smsMessage);
            sendLog(smsMessage, "ERROR",
                    "SMS validation failed: " + validationError);
            return smsMessage;
        }

        try {
            String twilioSid = twilioGateway.sendSms(payload.getTo(), payload.getMessage());
            smsMessage.setStatus(SmsStatus.SENT);
            smsMessage.setTwilioSid(twilioSid);
            smsMessage.setSentAt(LocalDateTime.now());
            smsMessage = repository.save(smsMessage);
            sendLog(smsMessage, "INFO",
                    "SMS sent successfully to " + payload.getTo());
        } catch (ApiException ex) {
            smsMessage.setStatus(SmsStatus.FAILED);
            smsMessage.setFailureReason(ex.getMessage());
            smsMessage = repository.save(smsMessage);
            sendLog(smsMessage, "ERROR",
                    "SMS delivery failed: " + ex.getMessage());
        } catch (Exception ex) {
            smsMessage.setStatus(SmsStatus.FAILED);
            smsMessage.setFailureReason(ex.getMessage());
            smsMessage = repository.save(smsMessage);
            sendLog(smsMessage, "ERROR",
                    "SMS delivery failed: " + ex.getMessage());
        }

        return smsMessage;
    }

    private String validate(SmsJobPayload payload) {
        if (payload.getTo() == null || payload.getTo().isBlank()) {
            return "Phone number is required";
        }
        if (!PHONE_PATTERN.matcher(payload.getTo()).matches()) {
            return "Invalid phone number format (expected E.164)";
        }
        if (payload.getMessage() == null || payload.getMessage().isBlank()) {
            return "Message body is required";
        }
        if (payload.getMessage().length() > MAX_MESSAGE_LENGTH) {
            return "Message exceeds maximum length of " + MAX_MESSAGE_LENGTH + " characters";
        }
        return null;
    }

    private void sendLog(SmsMessage smsMessage, String level, String logMessage) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("smsMessageId", smsMessage.getId() != null ? smsMessage.getId().toString() : null);
        metadata.put("to", smsMessage.getTo());
        metadata.put("status", smsMessage.getStatus().name());

        if (smsMessage.getTwilioSid() != null) {
            metadata.put("twilioSid", smsMessage.getTwilioSid());
        }
        if (smsMessage.getValidationError() != null) {
            metadata.put("error", smsMessage.getValidationError());
        }
        if (smsMessage.getFailureReason() != null) {
            metadata.put("error", smsMessage.getFailureReason());
        }

        LogRequest request = LogRequest.builder()
                .serviceName("sender-sms")
                .logLevel(level)
                .message(logMessage)
                .correlationId(smsMessage.getCorrelationId())
                .actionId(smsMessage.getActionId())
                .metadata(metadata)
                .build();

        loggerClient.sendLog(request);
    }
}
