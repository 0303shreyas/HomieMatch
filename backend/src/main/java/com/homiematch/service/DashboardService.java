package com.homiematch.service;

import com.homiematch.dto.dashboard.AdminDashboardResponse;
import com.homiematch.dto.dashboard.OwnerDashboardResponse;
import com.homiematch.dto.dashboard.TenantDashboardResponse;
import com.homiematch.dto.interest.InterestResponse;
import com.homiematch.dto.listing.ListingSummaryResponse;
import com.homiematch.dto.notification.NotificationResponse;
import com.homiematch.entity.CompatibilityScore;
import com.homiematch.entity.Listing;
import com.homiematch.entity.User;
import com.homiematch.enums.EmailStatus;
import com.homiematch.enums.InterestStatus;
import com.homiematch.enums.ListingStatus;
import com.homiematch.enums.Role;
import com.homiematch.enums.SortOption;
import com.homiematch.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

/** Module 9 - Dashboard & Analytics for all three roles. */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ListingRepository listingRepository;
    private final InterestRepository interestRepository;
    private final CompatibilityScoreRepository compatibilityScoreRepository;
    private final UserRepository userRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final EmailLogRepository emailLogRepository;
    private final ActivityLogRepository activityLogRepository;
    private final SearchService searchService;
    private final ListingService listingService;
    private final InterestService interestService;
    private final NotificationService notificationService;
    private final ChatService chatService;

    @Transactional(readOnly = true)
    public TenantDashboardResponse tenantDashboard(User tenant) {
        List<ListingSummaryResponse> recommended = searchService.search(
                tenant, null, null, null, null, null, null, null, null,
                SortOption.HIGHEST_COMPATIBILITY, 0, 6).content();

        List<ListingSummaryResponse> saved = searchService.getSaved(tenant);
        List<ListingSummaryResponse> recentlyViewed = searchService.getRecentlyViewed(tenant);

        List<InterestResponse> active = interestService.getSent(tenant).stream()
                .filter(i -> i.status() == InterestStatus.PENDING || i.status() == InterestStatus.ACCEPTED)
                .toList();

        long unreadMessages = chatService.getConversations(tenant).stream()
                .mapToLong(c -> c.unreadCount()).sum();

        List<NotificationResponse> notifications = notificationService.getForUser(tenant.getId()).stream().limit(10).toList();

        double avgCompatibility = recommended.stream()
                .filter(l -> l.compatibilityScore() != null)
                .mapToInt(ListingSummaryResponse::compatibilityScore)
                .average().orElse(0);

        return new TenantDashboardResponse(recommended, saved, recentlyViewed, active, unreadMessages, notifications, avgCompatibility);
    }

    @Transactional(readOnly = true)
    public OwnerDashboardResponse ownerDashboard(User owner) {
        List<Listing> listings = listingRepository.findByOwnerIdAndDeletedFalseOrderByCreatedAtDesc(owner.getId());
        List<UUID> listingIds = listings.stream().map(Listing::getId).toList();

        long active = listingRepository.countByOwnerIdAndStatusAndDeletedFalse(owner.getId(), ListingStatus.ACTIVE);
        long filled = listingRepository.countByOwnerIdAndStatusAndDeletedFalse(owner.getId(), ListingStatus.FILLED);
        long pending = interestRepository.countByOwnerIdAndStatus(owner.getId(), InterestStatus.PENDING);
        long accepted = interestRepository.countByOwnerIdAndStatus(owner.getId(), InterestStatus.ACCEPTED);
        long rejected = interestRepository.countByOwnerIdAndStatus(owner.getId(), InterestStatus.REJECTED);

        long totalViews = listings.stream().mapToLong(Listing::getViewCount).sum();

        List<CompatibilityScore> scores = listingIds.isEmpty() ? List.of() : compatibilityScoreRepository.findByListingIdIn(listingIds);
        double avgScore = scores.stream().mapToInt(CompatibilityScore::getScore).average().orElse(0);

        double acceptanceRate = (accepted + rejected) == 0 ? 0 : (accepted * 100.0) / (accepted + rejected);

        long unreadMessages = chatService.getConversations(owner).stream().mapToLong(c -> c.unreadCount()).sum();

        List<ListingSummaryResponse> summaries = listings.stream().map(l -> listingService.toSummary(l, null)).toList();
        List<NotificationResponse> notifications = notificationService.getForUser(owner.getId()).stream().limit(10).toList();

        return new OwnerDashboardResponse(active, filled, pending, totalViews, avgScore, acceptanceRate, unreadMessages, summaries, notifications);
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse adminDashboard() {
        long totalUsers = userRepository.countByDeletedFalse();
        long totalOwners = userRepository.countByRoleAndDeletedFalse(Role.OWNER);
        long totalTenants = userRepository.countByRoleAndDeletedFalse(Role.TENANT);
        long totalListings = listingRepository.countByDeletedFalse();
        long activeListings = listingRepository.countByStatusAndDeletedFalse(ListingStatus.ACTIVE);
        long filledListings = listingRepository.countByStatusAndDeletedFalse(ListingStatus.FILLED);
        long pendingInterests = interestRepository.countByStatus(InterestStatus.PENDING);
        long totalMessages = chatMessageRepository.count();
        long aiRequests = activityLogRepository.countByEventType("GEMINI_REQUEST");
        long emailsSent = emailLogRepository.countByStatus(EmailStatus.SENT);
        long emailsFailed = emailLogRepository.countByStatus(EmailStatus.FAILED);

        DateTimeFormatter fmt = DateTimeFormatter.ISO_INSTANT;
        List<AdminDashboardResponse.RecentActivityItem> recent = activityLogRepository
                .findAllByOrderByCreatedAtDesc(PageRequest.of(0, 20))
                .stream()
                .map(a -> new AdminDashboardResponse.RecentActivityItem(
                        a.getEventType(), a.getDescription(), a.getCreatedAt().atOffset(ZoneOffset.UTC).format(fmt)))
                .toList();

        return new AdminDashboardResponse(totalUsers, totalOwners, totalTenants, totalListings, activeListings,
                filledListings, pendingInterests, totalMessages, aiRequests, emailsSent, emailsFailed, recent);
    }
}
