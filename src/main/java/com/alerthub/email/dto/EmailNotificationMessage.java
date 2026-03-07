package com.alerthub.email.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmailNotificationMessage {

    private String recipient;
    private String subject;
    private String body;
}
