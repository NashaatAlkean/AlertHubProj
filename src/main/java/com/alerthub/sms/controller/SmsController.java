package com.alerthub.sms.controller;

import com.alerthub.sms.dto.SmsJobPayload;
import com.alerthub.sms.dto.SmsMessageResponse;
import com.alerthub.sms.entity.SmsMessage;
import com.alerthub.sms.enums.SmsStatus;
import com.alerthub.sms.exception.ResourceNotFoundException;
import com.alerthub.sms.repository.SmsMessageRepository;
import com.alerthub.sms.service.SmsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/sms")
@RequiredArgsConstructor
@Tag(name = "SMS Messages", description = "Query and manage SMS message records")
public class SmsController {

    private final SmsMessageRepository repository;
    private final SmsService smsService;

    @GetMapping("/messages")
    @Operation(summary = "List SMS messages", description = "Paginated list with optional status filter")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Page of SMS records"),
            @ApiResponse(responseCode = "400", description = "Invalid status value")
    })
    public ResponseEntity<Map<String, Object>> getMessages(
            @Parameter(description = "Zero-based page index") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size (max 100)") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Filter by status") @RequestParam(required = false) SmsStatus status) {

        size = Math.min(size, 100);
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "receivedAt"));

        Page<SmsMessage> resultPage = (status != null)
                ? repository.findByStatus(status, pageable)
                : repository.findAll(pageable);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("content", resultPage.getContent().stream().map(this::toResponse).toList());
        response.put("totalElements", resultPage.getTotalElements());
        response.put("totalPages", resultPage.getTotalPages());
        response.put("currentPage", resultPage.getNumber());
        response.put("size", resultPage.getSize());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/messages/{id}")
    @Operation(summary = "Get SMS message by ID", description = "Retrieve a single SMS record by UUID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "SMS record found"),
            @ApiResponse(responseCode = "404", description = "SMS record not found")
    })
    public ResponseEntity<SmsMessageResponse> getMessage(
            @Parameter(description = "SMS record UUID") @PathVariable UUID id) {

        SmsMessage entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "SMS message not found with id: " + id));

        return ResponseEntity.ok(toResponse(entity));
    }

    private SmsMessageResponse toResponse(SmsMessage entity) {
        return SmsMessageResponse.builder()
                .id(entity.getId())
                .to(entity.getTo())
                .message(entity.getMessage())
                .actionId(entity.getActionId())
                .correlationId(entity.getCorrelationId())
                .receivedAt(entity.getReceivedAt())
                .status(entity.getStatus())
                .validationError(entity.getValidationError())
                .twilioSid(entity.getTwilioSid())
                .sentAt(entity.getSentAt())
                .failureReason(entity.getFailureReason())
                .build();
    }
}
