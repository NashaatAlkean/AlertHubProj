package com.alerthub.email.controller;

import com.alerthub.email.dto.EmailTestRequest;
import com.alerthub.email.exception.EmailSendingException;
import com.alerthub.email.exception.GlobalExceptionHandler;
import com.alerthub.email.service.EmailService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EmailController.class)
@Import(GlobalExceptionHandler.class)
class EmailControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmailService emailService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void sendTestEmail_validRequest_returns200() throws Exception {
        doNothing().when(emailService).sendTestEmail(any(EmailTestRequest.class));

        String requestBody = objectMapper.writeValueAsString(
                EmailTestRequest.builder()
                        .recipient("user@example.com")
                        .subject("Test")
                        .body("Hello")
                        .build()
        );

        mockMvc.perform(post("/api/email/test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Email sent successfully to user@example.com"));
    }

    @Test
    void sendTestEmail_invalidRecipient_returns400() throws Exception {
        String requestBody = objectMapper.writeValueAsString(
                EmailTestRequest.builder()
                        .recipient("")
                        .subject("Test")
                        .body("Hello")
                        .build()
        );

        mockMvc.perform(post("/api/email/test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void sendTestEmail_smtpFailure_returns500() throws Exception {
        doThrow(new EmailSendingException("SMTP connection refused", new RuntimeException()))
                .when(emailService).sendTestEmail(any(EmailTestRequest.class));

        String requestBody = objectMapper.writeValueAsString(
                EmailTestRequest.builder()
                        .recipient("user@example.com")
                        .subject("Test")
                        .body("Hello")
                        .build()
        );

        mockMvc.perform(post("/api/email/test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false));
    }
}
