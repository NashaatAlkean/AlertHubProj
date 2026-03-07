CREATE TABLE sms_messages (
    id               CHAR(36)      NOT NULL,
    phone_to         VARCHAR(20)   NOT NULL,
    message          VARCHAR(1600) NOT NULL,
    action_id        VARCHAR(255)  NULL,
    correlation_id   VARCHAR(255)  NULL,
    received_at      DATETIME(3)   NOT NULL,
    status           VARCHAR(20)   NOT NULL,
    validation_error TEXT          NULL,
    twilio_sid       VARCHAR(40)   NULL,
    sent_at          DATETIME(3)   NULL,
    failure_reason   TEXT          NULL,
    PRIMARY KEY (id),
    INDEX idx_sms_status (status),
    INDEX idx_sms_received_at (received_at),
    INDEX idx_sms_correlation_id (correlation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
