package com.homiematch.dto.admin;

import com.homiematch.enums.ListingStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ListingAdminResponse(
        UUID id,
        String title,
        String ownerName,
        String city,
        BigDecimal monthlyRent,
        ListingStatus status,
        boolean deleted,
        Instant createdAt
) {}
