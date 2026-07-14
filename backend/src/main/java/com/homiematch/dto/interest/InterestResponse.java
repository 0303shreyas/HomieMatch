package com.homiematch.dto.interest;

import com.homiematch.enums.InterestStatus;

import java.time.Instant;
import java.util.UUID;

public record InterestResponse(
        UUID id,
        UUID listingId,
        String listingTitle,
        UUID tenantId,
        String tenantName,
        UUID ownerId,
        String ownerName,
        InterestStatus status,
        Integer compatibilityScoreSnapshot,
        Instant createdAt
) {}
