package com.alerthub.sms.consumer;

import com.alerthub.sms.client.LoggerClient;
import com.alerthub.sms.dto.LogRequest;
import com.alerthub.sms.dto.SmsJobPayload;
import com.alerthub.sms.entity.SmsMessage;
import com.alerthub.sms.enums.SmsStatus;
import com.alerthub.sms.repository.SmsMessageRepository;
import com.alerthub.sms.service.SmsService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class SmsKafkaConsumer {

    private final ObjectMapper objectMapper;
    private final SmsService smsService;
    private final SmsMessageRepository repository;
    private final LoggerClient loggerClient;

    @KafkaListener(topics = "${sms.topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(String payload) {
        try {
            SmsJobPayload jobPayload = objectMapper.readValue(payload, SmsJobPayload.class);
            smsService.processSms(jobPayload);
        } catch (JsonProcessingException ex) {
            log.error("Failed to parse Kafka message: {}", ex.getMessage());
            handleMalformedMessage(payload, ex);
        } catch (Exception ex) {
            log.error("Unexpected error processing Kafka message: {}", ex.getMessage(), ex);
        }
    }

    private void handleMalformedMessage(String rawPayload, JsonProcessingException ex) {
        try {
            SmsMessage failed = SmsMessage.builder()
                    .to("UNKNOWN")
                    .message(rawPayload.length() > 1600 ? rawPayload.substring(0, 1600) : rawPayload)
                    .receivedAt(LocalDateTime.now())
                    .status(SmsStatus.VALIDATION_FAILED)
                    .validationError("Malformed JSON: " + ex.getOriginalMessage())
                    .build();
            repository.save(failed);

            loggerClient.sendLog(LogRequest.builder()
                    .serviceName("sender-sms")
                    .logLevel("ERROR")
                    .message("Malformed Kafka message: " + ex.getOriginalMessage())
                    .metadata(Map.of("rawPayload",
                            rawPayload.length() > 500 ? rawPayload.substring(0, 500) : rawPayload))
                    .build());
        } catch (Exception dbEx) {
            log.error("Failed to persist malformed message record: {}", dbEx.getMessage());
        }
    }
}
