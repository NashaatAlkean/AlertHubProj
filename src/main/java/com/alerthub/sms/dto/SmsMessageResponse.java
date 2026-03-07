package com.alerthub.sms.dto;

import com.alerthub.sms.enums.SmsStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SmsMessageResponse {

    private UUID id;
    private String to;
    private String message;
    private String actionId;
    private String correlationId;
    private LocalDateTime receivedAt;
    private SmsStatus status;
    private String validationError;
    private String twilioSid;
    private LocalDateTime sentAt;
    private String failureReason;
}
