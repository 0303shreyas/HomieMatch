package com.homiematch.dto.dashboard;

import com.homiematch.dto.listing.ListingSummaryResponse;
import com.homiematch.dto.interest.InterestResponse;
import com.homiematch.dto.notification.NotificationResponse;

import java.util.List;

public record TenantDashboardResponse(
        List<ListingSummaryResponse> recommendedListings,
        List<ListingSummaryResponse> savedListings,
        List<ListingSummaryResponse> recentlyViewed,
        List<InterestResponse> activeInterests,
        long unreadMessages,
        List<NotificationResponse> notifications,
        double averageCompatibility
) {}
