package com.alerthub.email.controller;

import com.alerthub.email.dto.EmailResponse;
import com.alerthub.email.dto.EmailTestRequest;
import com.alerthub.email.service.EmailService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/email")
@RequiredArgsConstructor
@Tag(name = "Email", description = "Email sending and health check endpoints")
public class EmailController {

    private final EmailService emailService;

    @Operation(summary = "Send a test email", description = "Send a test email manually to verify SMTP configuration")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Email sent successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request (missing or invalid fields)"),
            @ApiResponse(responseCode = "500", description = "Email sending failed (SMTP error)")
    })
    @PostMapping("/test")
    public ResponseEntity<EmailResponse> sendTestEmail(@Valid @RequestBody EmailTestRequest request) {
        log.info("Received test email request for recipient: {}", request.getRecipient());
        emailService.sendTestEmail(request);
        return ResponseEntity.ok(
                EmailResponse.success("Email sent successfully to " + request.getRecipient())
        );
    }

    @Operation(summary = "Health check", description = "Check if the Email Microservice is running")
    @ApiResponse(responseCode = "200", description = "Service is healthy")
    @GetMapping("/health")
    public ResponseEntity<EmailResponse> healthCheck() {
        return ResponseEntity.ok(
                EmailResponse.success("Email Microservice is running")
        );
    }
}
