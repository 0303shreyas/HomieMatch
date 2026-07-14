package com.homiematch.repository;

import com.homiematch.entity.EmailLog;
import com.homiematch.enums.EmailStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface EmailLogRepository extends JpaRepository<EmailLog, UUID> {
    long countByStatus(EmailStatus status);
}
