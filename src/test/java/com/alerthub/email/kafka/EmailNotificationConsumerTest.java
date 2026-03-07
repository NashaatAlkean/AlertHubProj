package com.alerthub.email.kafka;

import com.alerthub.email.dto.EmailNotificationMessage;
import com.alerthub.email.service.EmailService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailNotificationConsumerTest {

    @Mock
    private EmailService emailService;

    @InjectMocks
    private EmailNotificationConsumer consumer;

    @Test
    void consume_validMessage_delegatesToService() {
        EmailNotificationMessage message = EmailNotificationMessage.builder()
                .recipient("user@example.com")
                .subject("Alert")
                .body("CPU usage is high")
                .build();

        consumer.consume(message);

        verify(emailService).processEmailNotification(message);
    }

    @Test
    void consume_serviceThrowsException_doesNotCrashConsumer() {
        EmailNotificationMessage message = EmailNotificationMessage.builder()
                .recipient("user@example.com")
                .subject("Alert")
                .body("CPU usage is high")
                .build();

        doThrow(new RuntimeException("Unexpected error"))
                .when(emailService).processEmailNotification(message);

        consumer.consume(message);

        verify(emailService).processEmailNotification(message);
    }
}
