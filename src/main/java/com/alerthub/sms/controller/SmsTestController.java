package com.alerthub.sms.controller;

import com.alerthub.sms.dto.SmsJobPayload;
import com.alerthub.sms.dto.SmsMessageResponse;
import com.alerthub.sms.entity.SmsMessage;
import com.alerthub.sms.service.SmsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@ConditionalOnProperty(name = "sms.test-endpoint.enabled", havingValue = "true")
@Tag(name = "SMS Test", description = "Manual test endpoint (disabled by default)")
public class SmsTestController {

    private final SmsService smsService;

    @PostMapping("/sms/test")
    @Operation(summary = "Send a test SMS",
            description = "Manually trigger an SMS send. Only available when sms.test-endpoint.enabled=true")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "SMS processed"),
            @ApiResponse(responseCode = "400", description = "Validation error")
    })
    public ResponseEntity<SmsMessageResponse> sendTestSms(@RequestBody SmsJobPayload payload) {
        SmsMessage result = smsService.processSms(payload);

        SmsMessageResponse response = SmsMessageResponse.builder()
                .id(result.getId())
                .to(result.getTo())
                .message(result.getMessage())
                .actionId(result.getActionId())
                .correlationId(result.getCorrelationId())
                .receivedAt(result.getReceivedAt())
                .status(result.getStatus())
                .validationError(result.getValidationError())
                .twilioSid(result.getTwilioSid())
                .sentAt(result.getSentAt())
                .failureReason(result.getFailureReason())
                .build();

        return ResponseEntity.ok(response);
    }
}
