package com.homiematch.dto.dashboard;

import com.homiematch.dto.listing.ListingSummaryResponse;
import com.homiematch.dto.notification.NotificationResponse;

import java.util.List;

public record OwnerDashboardResponse(
        long activeListings,
        long filledListings,
        long pendingRequests,
        long totalViews,
        double averageCompatibilityScore,
        double acceptanceRate,
        long unreadMessages,
        List<ListingSummaryResponse> listings,
        List<NotificationResponse> notifications
) {}
