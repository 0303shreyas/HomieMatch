package com.homiematch.dto.listing;

import com.homiematch.enums.ListingStatus;
import com.homiematch.enums.RoomType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ListingSummaryResponse(
        UUID id,
        String title,
        BigDecimal monthlyRent,
        String city,
        String area,
        LocalDate availableFrom,
        RoomType roomType,
        ListingStatus status,
        long viewCount,
        String coverImage,
        Integer compatibilityScore,
        String matchCategory
) {}
