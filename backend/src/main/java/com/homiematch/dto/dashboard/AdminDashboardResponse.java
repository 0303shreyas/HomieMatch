package com.homiematch.dto.dashboard;

import java.util.List;

public record AdminDashboardResponse(
        long totalUsers,
        long totalOwners,
        long totalTenants,
        long totalListings,
        long activeListings,
        long filledListings,
        long pendingInterests,
        long totalMessages,
        long aiRequestsProcessed,
        long emailsSent,
        long emailsFailed,
        List<RecentActivityItem> recentActivity
) {
    public record RecentActivityItem(String eventType, String description, String createdAt) {}
}
