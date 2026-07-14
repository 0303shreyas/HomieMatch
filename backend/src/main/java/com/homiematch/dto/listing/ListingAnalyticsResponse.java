package com.homiematch.dto.listing;

import java.util.UUID;

public record ListingAnalyticsResponse(
        UUID listingId,
        long viewCount,
        long pendingInterests,
        long acceptedInterests,
        long rejectedInterests,
        Double averageCompatibilityScore
) {}
