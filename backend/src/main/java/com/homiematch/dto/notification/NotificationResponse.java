package com.homiematch.dto.notification;

import com.homiematch.enums.NotificationType;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        NotificationType type,
        String title,
        String message,
        UUID relatedEntityId,
        boolean isRead,
        Instant createdAt
) {}
