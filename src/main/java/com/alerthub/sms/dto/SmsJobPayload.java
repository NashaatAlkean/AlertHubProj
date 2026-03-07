package com.alerthub.sms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SmsJobPayload {

    private String to;
    private String message;
    private String actionId;
    private String correlationId;
    private String timestamp;
}
