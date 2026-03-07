package com.alerthub.email.kafka;

import com.alerthub.email.dto.EmailNotificationMessage;
import com.alerthub.email.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailNotificationConsumer {

    private final EmailService emailService;

    @KafkaListener(
            topics = "email-notifications",
            groupId = "email-service-group",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(EmailNotificationMessage message) {
        log.info("Received email notification from Kafka for recipient: {}",
                message != null ? message.getRecipient() : "null");

        try {
            emailService.processEmailNotification(message);
        } catch (Exception e) {
            log.error("Unexpected error processing Kafka email notification. Error: {}",
                    e.getMessage(), e);
        }
    }
}
