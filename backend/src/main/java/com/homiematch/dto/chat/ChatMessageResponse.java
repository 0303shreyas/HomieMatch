package com.homiematch.dto.chat;

import java.time.Instant;
import java.util.UUID;

public record ChatMessageResponse(
        UUID id,
        UUID interestId,
        UUID senderId,
        String senderName,
        String content,
        Instant sentAt,
        boolean read
) {}
