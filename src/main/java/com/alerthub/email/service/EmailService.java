package com.alerthub.email.service;

import com.alerthub.email.dto.EmailNotificationMessage;
import com.alerthub.email.dto.EmailTestRequest;
import com.alerthub.email.entity.EmailRecord;
import com.alerthub.email.entity.EmailStatus;
import com.alerthub.email.exception.EmailSendingException;
import com.alerthub.email.exception.InvalidPayloadException;
import com.alerthub.email.provider.EmailProvider;
import com.alerthub.email.repository.EmailRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final EmailProvider emailProvider;
    private final EmailRecordRepository emailRecordRepository;

    /**
     * Called by the Kafka consumer. Catches all exceptions internally so the
     * consumer never crashes on an individual message failure.
     */
    public void processEmailNotification(EmailNotificationMessage message) {
        log.info("Processing email notification for recipient: {}", message.getRecipient());

        try {
            validateNotificationMessage(message);
        } catch (InvalidPayloadException e) {
            log.warn("Validation failed for Kafka message: {}", e.getMessage());
            persistFailedRecord(message.getRecipient(), message.getSubject(),
                    message.getBody(), e.getMessage());
            return;
        }

        sendAndPersist(message.getRecipient(), message.getSubject(), message.getBody());
    }

    /**
     * Called by the REST controller. Throws on failure so the exception handler
     * can map it to the appropriate HTTP status.
     */
    public void sendTestEmail(EmailTestRequest request) {
        log.info("Processing test email request for recipient: {}", request.getRecipient());

        EmailRecord record = buildRecord(request.getRecipient(), request.getSubject(), request.getBody());

        try {
            emailProvider.sendEmail(request.getRecipient(), request.getSubject(), request.getBody());
            record.setStatus(EmailStatus.SENT);
            log.info("Test email delivered successfully to: {}", request.getRecipient());
        } catch (EmailSendingException e) {
            record.setStatus(EmailStatus.FAILED);
            record.setErrorMessage(e.getMessage());
            log.error("Test email delivery failed for: {}. Error: {}",
                    request.getRecipient(), e.getMessage());
            persistRecord(record);
            throw e;
        }

        persistRecord(record);
    }

    private void sendAndPersist(String recipient, String subject, String body) {
        EmailRecord record = buildRecord(recipient, subject, body);

        try {
            emailProvider.sendEmail(recipient, subject, body);
            record.setStatus(EmailStatus.SENT);
            log.info("Email delivered successfully to: {}, subject: {}", recipient, subject);
        } catch (EmailSendingException e) {
            record.setStatus(EmailStatus.FAILED);
            record.setErrorMessage(e.getMessage());
            log.error("Email delivery failed for: {}, subject: {}. Error: {}",
                    recipient, subject, e.getMessage());
        }

        persistRecord(record);
    }

    private void persistFailedRecord(String recipient, String subject, String body, String error) {
        EmailRecord record = buildRecord(recipient, subject, body);
        record.setStatus(EmailStatus.FAILED);
        record.setErrorMessage(error);
        persistRecord(record);
    }

    private EmailRecord buildRecord(String recipient, String subject, String body) {
        return EmailRecord.builder()
                .recipient(recipient != null ? recipient : "unknown")
                .subject(subject != null ? subject : "")
                .body(body != null ? body : "")
                .build();
    }

    private void persistRecord(EmailRecord record) {
        try {
            emailRecordRepository.save(record);
            log.debug("Email record persisted with status: {} for recipient: {}",
                    record.getStatus(), record.getRecipient());
        } catch (Exception e) {
            log.error("Failed to persist email record for: {}. Error: {}",
                    record.getRecipient(), e.getMessage(), e);
        }
    }

    private void validateNotificationMessage(EmailNotificationMessage message) {
        if (message.getRecipient() == null || message.getRecipient().isBlank()) {
            throw new InvalidPayloadException("Recipient must not be blank");
        }
        if (message.getSubject() == null || message.getSubject().isBlank()) {
            throw new InvalidPayloadException("Subject must not be blank");
        }
        if (message.getBody() == null || message.getBody().isBlank()) {
            throw new InvalidPayloadException("Body must not be blank");
        }
    }
}
