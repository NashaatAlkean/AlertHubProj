package com.alerthub.email.service;

import com.alerthub.email.dto.EmailNotificationMessage;
import com.alerthub.email.dto.EmailTestRequest;
import com.alerthub.email.entity.EmailRecord;
import com.alerthub.email.entity.EmailStatus;
import com.alerthub.email.exception.EmailSendingException;
import com.alerthub.email.provider.EmailProvider;
import com.alerthub.email.repository.EmailRecordRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private EmailProvider emailProvider;

    @Mock
    private EmailRecordRepository emailRecordRepository;

    @InjectMocks
    private EmailService emailService;

    @Test
    void processEmailNotification_validMessage_persistsSentRecord() {
        EmailNotificationMessage message = EmailNotificationMessage.builder()
                .recipient("user@example.com")
                .subject("Test Subject")
                .body("Test Body")
                .build();

        when(emailRecordRepository.save(any(EmailRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        emailService.processEmailNotification(message);

        verify(emailProvider).sendEmail("user@example.com", "Test Subject", "Test Body");

        ArgumentCaptor<EmailRecord> captor = ArgumentCaptor.forClass(EmailRecord.class);
        verify(emailRecordRepository).save(captor.capture());
        EmailRecord saved = captor.getValue();
        assertEquals(EmailStatus.SENT, saved.getStatus());
        assertEquals("user@example.com", saved.getRecipient());
        assertNull(saved.getErrorMessage());
    }

    @Test
    void processEmailNotification_smtpFailure_persistsFailedRecord() {
        EmailNotificationMessage message = EmailNotificationMessage.builder()
                .recipient("user@example.com")
                .subject("Test Subject")
                .body("Test Body")
                .build();

        doThrow(new EmailSendingException("SMTP connection refused", new RuntimeException()))
                .when(emailProvider).sendEmail(anyString(), anyString(), anyString());
        when(emailRecordRepository.save(any(EmailRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        emailService.processEmailNotification(message);

        ArgumentCaptor<EmailRecord> captor = ArgumentCaptor.forClass(EmailRecord.class);
        verify(emailRecordRepository).save(captor.capture());
        EmailRecord saved = captor.getValue();
        assertEquals(EmailStatus.FAILED, saved.getStatus());
        assertNotNull(saved.getErrorMessage());
    }

    @Test
    void processEmailNotification_validationFailure_persistsFailedRecord() {
        EmailNotificationMessage message = EmailNotificationMessage.builder()
                .recipient("")
                .subject("Test Subject")
                .body("Test Body")
                .build();

        when(emailRecordRepository.save(any(EmailRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        emailService.processEmailNotification(message);

        verify(emailProvider, never()).sendEmail(anyString(), anyString(), anyString());

        ArgumentCaptor<EmailRecord> captor = ArgumentCaptor.forClass(EmailRecord.class);
        verify(emailRecordRepository).save(captor.capture());
        EmailRecord saved = captor.getValue();
        assertEquals(EmailStatus.FAILED, saved.getStatus());
        assertTrue(saved.getErrorMessage().contains("Recipient"));
    }

    @Test
    void sendTestEmail_validRequest_persistsSentRecord() {
        EmailTestRequest request = EmailTestRequest.builder()
                .recipient("user@example.com")
                .subject("Test Subject")
                .body("Test Body")
                .build();

        when(emailRecordRepository.save(any(EmailRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        emailService.sendTestEmail(request);

        verify(emailProvider).sendEmail("user@example.com", "Test Subject", "Test Body");

        ArgumentCaptor<EmailRecord> captor = ArgumentCaptor.forClass(EmailRecord.class);
        verify(emailRecordRepository).save(captor.capture());
        assertEquals(EmailStatus.SENT, captor.getValue().getStatus());
    }

    @Test
    void sendTestEmail_smtpFailure_persistsFailedAndThrows() {
        EmailTestRequest request = EmailTestRequest.builder()
                .recipient("user@example.com")
                .subject("Test Subject")
                .body("Test Body")
                .build();

        doThrow(new EmailSendingException("SMTP error", new RuntimeException()))
                .when(emailProvider).sendEmail(anyString(), anyString(), anyString());
        when(emailRecordRepository.save(any(EmailRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertThrows(EmailSendingException.class, () -> emailService.sendTestEmail(request));

        ArgumentCaptor<EmailRecord> captor = ArgumentCaptor.forClass(EmailRecord.class);
        verify(emailRecordRepository).save(captor.capture());
        assertEquals(EmailStatus.FAILED, captor.getValue().getStatus());
    }
}
