package com.homiematch.service;

import com.homiematch.dto.listing.ListingAnalyticsResponse;
import com.homiematch.dto.listing.ListingRequest;
import com.homiematch.dto.listing.ListingResponse;
import com.homiematch.dto.listing.ListingSummaryResponse;
import com.homiematch.entity.CompatibilityScore;
import com.homiematch.entity.Listing;
import com.homiematch.entity.ListingImage;
import com.homiematch.entity.User;
import com.homiematch.enums.InterestStatus;
import com.homiematch.enums.ListingStatus;
import com.homiematch.enums.NotificationType;
import com.homiematch.enums.Role;
import com.homiematch.exception.BadRequestException;
import com.homiematch.exception.ResourceNotFoundException;
import com.homiematch.exception.UnauthorizedActionException;
import com.homiematch.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/** Module 3 - Property Listing Management. */
@Service
@RequiredArgsConstructor
public class ListingService {

    private final ListingRepository listingRepository;
    private final ListingImageRepository listingImageRepository;
    private final InterestRepository interestRepository;
    private final CompatibilityScoreRepository compatibilityScoreRepository;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;

    @Transactional
    public ListingResponse create(User owner, ListingRequest request) {
        requireOwner(owner);
        Listing listing = Listing.builder()
                .owner(owner)
                .title(request.title())
                .description(request.description())
                .monthlyRent(request.monthlyRent())
                .securityDeposit(request.securityDeposit())
                .city(request.city())
                .area(request.area())
                .fullAddress(request.fullAddress())
                .availableFrom(request.availableFrom())
                .roomType(request.roomType())
                .furnishingStatus(request.furnishingStatus())
                .preferredTenantGender(request.preferredTenantGender())
                .maxOccupancy(request.maxOccupancy())
                .status(ListingStatus.ACTIVE)
                .build();
        listing = listingRepository.save(listing);
        activityLogService.log(owner, "LISTING_CREATED", owner.getFullName() + " created listing \"" + listing.getTitle() + "\"");
        return toResponse(listing, null);
    }

    @Transactional
    public ListingResponse update(User owner, UUID listingId, ListingRequest request) {
        Listing listing = getOwnedListing(owner, listingId);
        listing.setTitle(request.title());
        listing.setDescription(request.description());
        listing.setMonthlyRent(request.monthlyRent());
        listing.setSecurityDeposit(request.securityDeposit());
        listing.setCity(request.city());
        listing.setArea(request.area());
        listing.setFullAddress(request.fullAddress());
        listing.setAvailableFrom(request.availableFrom());
        listing.setRoomType(request.roomType());
        listing.setFurnishingStatus(request.furnishingStatus());
        listing.setPreferredTenantGender(request.preferredTenantGender());
        listing.setMaxOccupancy(request.maxOccupancy());
        listingRepository.save(listing);
        activityLogService.log(owner, "LISTING_UPDATED", owner.getFullName() + " updated listing \"" + listing.getTitle() + "\"");
        return toResponse(listing, null);
    }

    @Transactional
    public void delete(User owner, UUID listingId) {
        Listing listing = getOwnedListing(owner, listingId);
        listingRepository.delete(listing);
        activityLogService.log(owner, "LISTING_DELETED", owner.getFullName() + " deleted listing \"" + listing.getTitle() + "\"");
    }

    @Transactional
    public List<String> addImages(User owner, UUID listingId, List<MultipartFile> files) {
        Listing listing = getOwnedListing(owner, listingId);
        List<String> urls = fileStorageService.storeAll(files, "listings");
        int startOrder = listing.getImages().size();
        for (int i = 0; i < urls.size(); i++) {
            ListingImage image = ListingImage.builder()
                    .listing(listing)
                    .imageUrl(urls.get(i))
                    .sortOrder(startOrder + i)
                    .build();
            listingImageRepository.save(image);
        }
        return urls;
    }

    @Transactional
    public ListingResponse updateStatus(User owner, UUID listingId, ListingStatus newStatus) {
        Listing listing = getOwnedListing(owner, listingId);
        listing.setStatus(newStatus);
        listingRepository.save(listing);

        if (newStatus == ListingStatus.FILLED) {
            List<com.homiematch.entity.Interest> active = interestRepository.findByListingIdAndStatusIn(
                    listingId, List.of(InterestStatus.PENDING, InterestStatus.ACCEPTED));
            for (com.homiematch.entity.Interest interest : active) {
                notificationService.notify(interest.getTenant(), NotificationType.LISTING_FILLED,
                        "Listing filled",
                        "\"" + listing.getTitle() + "\" has been marked as filled by the owner.",
                        listing.getId());
            }
            activityLogService.log(owner, "LISTING_FILLED", "Listing \"" + listing.getTitle() + "\" marked as filled");
        }
        return toResponse(listing, null);
    }

    @Transactional
    public ListingResponse getDetail(UUID listingId, User viewer) {
        Listing listing = listingRepository.findByIdAndDeletedFalse(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found"));

        if (viewer != null && viewer.getRole() == Role.TENANT && !viewer.getId().equals(listing.getOwner().getId())) {
            listing.setViewCount(listing.getViewCount() + 1);
            listingRepository.save(listing);
        }
        return toResponse(listing, null);
    }

    public List<ListingSummaryResponse> getMine(User owner) {
        return listingRepository.findByOwnerIdAndDeletedFalseOrderByCreatedAtDesc(owner.getId()).stream()
                .map(l -> toSummary(l, null))
                .toList();
    }

    public ListingAnalyticsResponse getAnalytics(User owner, UUID listingId) {
        Listing listing = getOwnedListing(owner, listingId);
        long pending = interestRepository.findByListingIdAndStatusIn(listingId, List.of(InterestStatus.PENDING)).size();
        long accepted = interestRepository.findByListingIdAndStatusIn(listingId, List.of(InterestStatus.ACCEPTED)).size();
        long rejected = interestRepository.findByListingIdAndStatusIn(listingId, List.of(InterestStatus.REJECTED)).size();

        List<CompatibilityScore> scores = compatibilityScoreRepository.findByTenantIdAndListingIdIn(owner.getId(), List.of(listingId));
        Double avg = scores.isEmpty() ? null : scores.stream().mapToInt(CompatibilityScore::getScore).average().orElse(0);

        return new ListingAnalyticsResponse(listing.getId(), listing.getViewCount(), pending, accepted, rejected, avg);
    }

    Listing getOwnedListing(User owner, UUID listingId) {
        Listing listing = listingRepository.findByIdAndDeletedFalse(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found"));
        if (!listing.getOwner().getId().equals(owner.getId())) {
            throw new UnauthorizedActionException("You do not own this listing");
        }
        return listing;
    }

    private void requireOwner(User user) {
        if (user.getRole() != Role.OWNER) {
            throw new BadRequestException("Only owners can manage listings");
        }
    }

    public ListingResponse toResponse(Listing listing, CompatibilityScore score) {
        List<String> images = listing.getImages().stream().map(ListingImage::getImageUrl).toList();
        return new ListingResponse(
                listing.getId(), listing.getOwner().getId(), listing.getOwner().getFullName(),
                listing.getTitle(), listing.getDescription(), listing.getMonthlyRent(), listing.getSecurityDeposit(),
                listing.getCity(), listing.getArea(), listing.getFullAddress(), listing.getAvailableFrom(),
                listing.getRoomType(), listing.getFurnishingStatus(), listing.getPreferredTenantGender(),
                listing.getMaxOccupancy(), listing.getStatus(), listing.getViewCount(), images, listing.getCreatedAt(),
                score != null ? score.getScore() : null,
                score != null ? score.getExplanation() : null,
                score != null ? score.getMatchCategory().name() : null
        );
    }

    public ListingSummaryResponse toSummary(Listing listing, CompatibilityScore score) {
        String cover = listing.getImages().isEmpty() ? null : listing.getImages().get(0).getImageUrl();
        return new ListingSummaryResponse(
                listing.getId(), listing.getTitle(), listing.getMonthlyRent(), listing.getCity(), listing.getArea(),
                listing.getAvailableFrom(), listing.getRoomType(), listing.getStatus(), listing.getViewCount(), cover,
                score != null ? score.getScore() : null,
                score != null ? score.getMatchCategory().name() : null
        );
    }
}
