package com.homiematch.dto.chat;

import java.time.Instant;
import java.util.UUID;

public record ConversationResponse(
        UUID interestId,
        UUID listingId,
        String listingTitle,
        UUID counterpartId,
        String counterpartName,
        String lastMessagePreview,
        Instant lastMessageAt,
        long unreadCount
) {}
