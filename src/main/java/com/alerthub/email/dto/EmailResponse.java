package com.alerthub.email.dto;

import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmailResponse {

    private boolean success;
    private String message;
    private LocalDateTime timestamp;

    public static EmailResponse success(String message) {
        return EmailResponse.builder()
                .success(true)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static EmailResponse failure(String message) {
        return EmailResponse.builder()
                .success(false)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();
    }
}
