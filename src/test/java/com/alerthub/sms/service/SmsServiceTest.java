package com.alerthub.sms.service;

import com.alerthub.sms.client.LoggerClient;
import com.alerthub.sms.dto.LogRequest;
import com.alerthub.sms.dto.SmsJobPayload;
import com.alerthub.sms.entity.SmsMessage;
import com.alerthub.sms.enums.SmsStatus;
import com.alerthub.sms.gateway.TwilioGateway;
import com.alerthub.sms.repository.SmsMessageRepository;
import com.twilio.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SmsServiceTest {

    @Mock
    private SmsMessageRepository repository;

    @Mock
    private TwilioGateway twilioGateway;

    @Mock
    private LoggerClient loggerClient;

    @InjectMocks
    private SmsService smsService;

    @Captor
    private ArgumentCaptor<SmsMessage> messageCaptor;

    @Captor
    private ArgumentCaptor<LogRequest> logCaptor;

    private final List<SmsStatus> savedStatuses = new ArrayList<>();

    private SmsJobPayload validPayload() {
        return SmsJobPayload.builder()
                .to("+972501234567")
                .message("Hello from AlertHub")
                .actionId("action-1")
                .correlationId("corr-123")
                .build();
    }

    @Test
    void testProcessSms_validPayload_statusSentAndTwilioSidStored() {
        savedStatuses.clear();
        when(repository.save(any(SmsMessage.class)))
                .thenAnswer(inv -> {
                    SmsMessage arg = inv.getArgument(0);
                    savedStatuses.add(arg.getStatus());
                    return arg;
                });
        when(twilioGateway.sendSms(anyString(), anyString()))
                .thenReturn("SM_test_sid_123");

        SmsMessage result = smsService.processSms(validPayload());

        assertThat(result.getStatus()).isEqualTo(SmsStatus.SENT);
        assertThat(result.getTwilioSid()).isEqualTo("SM_test_sid_123");
        assertThat(result.getSentAt()).isNotNull();

        verify(repository, times(2)).save(any(SmsMessage.class));
        assertThat(savedStatuses).containsExactly(SmsStatus.RECEIVED, SmsStatus.SENT);

        verify(twilioGateway).sendSms("+972501234567", "Hello from AlertHub");

        verify(loggerClient).sendLog(logCaptor.capture());
        assertThat(logCaptor.getValue().getLogLevel()).isEqualTo("INFO");
    }

    @Test
    void testProcessSms_emptyTo_statusValidationFailed() {
        SmsJobPayload payload = validPayload();
        payload.setTo("");

        when(repository.save(any(SmsMessage.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        SmsMessage result = smsService.processSms(payload);

        assertThat(result.getStatus()).isEqualTo(SmsStatus.VALIDATION_FAILED);
        assertThat(result.getValidationError()).contains("Phone number is required");

        verify(twilioGateway, never()).sendSms(anyString(), anyString());

        verify(loggerClient).sendLog(logCaptor.capture());
        assertThat(logCaptor.getValue().getLogLevel()).isEqualTo("ERROR");
    }

    @Test
    void testProcessSms_invalidPhoneFormat_statusValidationFailed() {
        SmsJobPayload payload = validPayload();
        payload.setTo("not-a-phone");

        when(repository.save(any(SmsMessage.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        SmsMessage result = smsService.processSms(payload);

        assertThat(result.getStatus()).isEqualTo(SmsStatus.VALIDATION_FAILED);
        assertThat(result.getValidationError()).contains("Invalid phone number format");

        verify(twilioGateway, never()).sendSms(anyString(), anyString());
    }

    @Test
    void testProcessSms_emptyMessage_statusValidationFailed() {
        SmsJobPayload payload = validPayload();
        payload.setMessage("");

        when(repository.save(any(SmsMessage.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        SmsMessage result = smsService.processSms(payload);

        assertThat(result.getStatus()).isEqualTo(SmsStatus.VALIDATION_FAILED);
        assertThat(result.getValidationError()).contains("Message body is required");

        verify(twilioGateway, never()).sendSms(anyString(), anyString());
    }

    @Test
    void testProcessSms_messageTooLong_statusValidationFailed() {
        SmsJobPayload payload = validPayload();
        payload.setMessage("x".repeat(1601));

        when(repository.save(any(SmsMessage.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        SmsMessage result = smsService.processSms(payload);

        assertThat(result.getStatus()).isEqualTo(SmsStatus.VALIDATION_FAILED);
        assertThat(result.getValidationError()).contains("maximum length");

        verify(twilioGateway, never()).sendSms(anyString(), anyString());
    }

    @Test
    void testProcessSms_twilioThrows_statusFailed() {
        when(repository.save(any(SmsMessage.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(twilioGateway.sendSms(anyString(), anyString()))
                .thenThrow(new ApiException("Twilio error 21211: Invalid phone number"));

        SmsMessage result = smsService.processSms(validPayload());

        assertThat(result.getStatus()).isEqualTo(SmsStatus.FAILED);
        assertThat(result.getFailureReason()).contains("Twilio error 21211");

        verify(loggerClient).sendLog(logCaptor.capture());
        assertThat(logCaptor.getValue().getLogLevel()).isEqualTo("ERROR");
    }

    @Test
    void testProcessSms_loggerDown_smsStillSent() {
        when(repository.save(any(SmsMessage.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(twilioGateway.sendSms(anyString(), anyString()))
                .thenReturn("SM_test_sid_456");
        doNothing().when(loggerClient).sendLog(any(LogRequest.class));

        SmsMessage result = smsService.processSms(validPayload());

        assertThat(result.getStatus()).isEqualTo(SmsStatus.SENT);
        assertThat(result.getTwilioSid()).isEqualTo("SM_test_sid_456");

        verify(loggerClient).sendLog(any(LogRequest.class));
        verify(repository, times(2)).save(any(SmsMessage.class));
    }
}
