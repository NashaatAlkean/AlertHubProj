package com.alerthub.sms.client;

import com.alerthub.sms.dto.LogRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Component
@RequiredArgsConstructor
public class LoggerClient {

    private final RestTemplate restTemplate;

    @Value("${logger.service.base-url}")
    private String loggerBaseUrl;

    /**
     * Sends a log entry to the Logger microservice. Failures are swallowed
     * and logged locally — Logger unavailability must never affect SMS processing.
     */
    public void sendLog(LogRequest request) {
        try {
            restTemplate.postForEntity(loggerBaseUrl + "/logs", request, Void.class);
        } catch (Exception ex) {
            log.warn("Failed to send log to Logger service: {}", ex.getMessage());
        }
    }
}
