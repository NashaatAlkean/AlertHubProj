package com.alerthub.sms.repository;

import com.alerthub.sms.entity.SmsMessage;
import com.alerthub.sms.enums.SmsStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface SmsMessageRepository extends JpaRepository<SmsMessage, UUID> {

    Page<SmsMessage> findByStatus(SmsStatus status, Pageable pageable);
}
