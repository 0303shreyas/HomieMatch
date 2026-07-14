package com.homiematch.dto.listing;

import com.homiematch.enums.FurnishingStatus;
import com.homiematch.enums.GenderPreference;
import com.homiematch.enums.ListingStatus;
import com.homiematch.enums.RoomType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ListingResponse(
        UUID id,
        UUID ownerId,
        String ownerName,
        String title,
        String description,
        BigDecimal monthlyRent,
        BigDecimal securityDeposit,
        String city,
        String area,
        String fullAddress,
        LocalDate availableFrom,
        RoomType roomType,
        FurnishingStatus furnishingStatus,
        GenderPreference preferredTenantGender,
        Integer maxOccupancy,
        ListingStatus status,
        long viewCount,
        List<String> images,
        Instant createdAt,
        Integer compatibilityScore,
        String compatibilityExplanation,
        String matchCategory
) {}
