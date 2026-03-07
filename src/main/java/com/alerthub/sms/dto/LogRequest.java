package com.alerthub.sms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogRequest {

    private String serviceName;
    private String logLevel;
    private String message;
    private String correlationId;
    private String actionId;
    private Map<String, Object> metadata;
}
