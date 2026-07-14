package com.homiematch.service;

import com.homiematch.dto.common.PageResponse;
import com.homiematch.dto.listing.ListingSummaryResponse;
import com.homiematch.entity.CompatibilityScore;
import com.homiematch.entity.Listing;
import com.homiematch.entity.RecentlyViewed;
import com.homiematch.entity.SavedListing;
import com.homiematch.entity.User;
import com.homiematch.enums.FurnishingStatus;
import com.homiematch.enums.GenderPreference;
import com.homiematch.enums.RoomType;
import com.homiematch.enums.SortOption;
import com.homiematch.exception.ResourceNotFoundException;
import com.homiematch.repository.ListingRepository;
import com.homiematch.repository.RecentlyViewedRepository;
import com.homiematch.repository.SavedListingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Module 4 - Listing Discovery & Search. */
@Service
@RequiredArgsConstructor
public class SearchService {

    /** How many candidate listings to pull before an in-memory compatibility sort. */
    private static final int COMPATIBILITY_SORT_POOL = 200;

    private final ListingRepository listingRepository;
    private final CompatibilityService compatibilityService;
    private final ListingService listingService;
    private final SavedListingRepository savedListingRepository;
    private final RecentlyViewedRepository recentlyViewedRepository;

    @Transactional(readOnly = true)
    public PageResponse<ListingSummaryResponse> search(
            User tenantOrNull, String keyword, String city, BigDecimal minBudget, BigDecimal maxBudget,
            RoomType roomType, FurnishingStatus furnishingStatus, GenderPreference gender,
            LocalDate availableFrom, SortOption sort, int page, int size) {

        if (sort == null) sort = SortOption.NEWEST;

        if (sort == SortOption.HIGHEST_COMPATIBILITY && tenantOrNull != null) {
            return searchSortedByCompatibility(tenantOrNull, keyword, city, minBudget, maxBudget, roomType, furnishingStatus, gender, availableFrom, page, size);
        }

        Sort dbSort = switch (sort) {
            case LOWEST_RENT -> Sort.by(Sort.Direction.ASC, "monthlyRent");
            case HIGHEST_RENT -> Sort.by(Sort.Direction.DESC, "monthlyRent");
            case OLDEST -> Sort.by(Sort.Direction.ASC, "createdAt");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
        Pageable pageable = PageRequest.of(page, size, dbSort);
        Page<Listing> results = listingRepository.search(
                blankToNull(keyword), blankToNull(city), minBudget, maxBudget, roomType, furnishingStatus, gender, availableFrom, pageable);

        Map<UUID, CompatibilityScore> scores = tenantOrNull != null
                ? compatibilityService.getOrComputeBatch(tenantOrNull, results.getContent())
                : Map.of();

        Page<ListingSummaryResponse> mapped = results.map(l -> listingService.toSummary(l, scores.get(l.getId())));
        return PageResponse.of(mapped);
    }

    private PageResponse<ListingSummaryResponse> searchSortedByCompatibility(
            User tenant, String keyword, String city, BigDecimal minBudget, BigDecimal maxBudget,
            RoomType roomType, FurnishingStatus furnishingStatus, GenderPreference gender,
            LocalDate availableFrom, int page, int size) {

        Pageable pool = PageRequest.of(0, COMPATIBILITY_SORT_POOL, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Listing> candidates = listingRepository.search(
                blankToNull(keyword), blankToNull(city), minBudget, maxBudget, roomType, furnishingStatus, gender, availableFrom, pool);

        Map<UUID, CompatibilityScore> scores = compatibilityService.getOrComputeBatch(tenant, candidates.getContent());

        List<Listing> sorted = candidates.getContent().stream()
                .sorted(Comparator.comparingInt((Listing l) -> scores.get(l.getId()).getScore()).reversed())
                .toList();

        int from = Math.min(page * size, sorted.size());
        int to = Math.min(from + size, sorted.size());
        List<ListingSummaryResponse> content = sorted.subList(from, to).stream()
                .map(l -> listingService.toSummary(l, scores.get(l.getId())))
                .toList();

        int totalPages = (int) Math.ceil(sorted.size() / (double) size);
        return new PageResponse<>(content, page, size, sorted.size(), Math.max(totalPages, 1), to >= sorted.size());
    }

    @Transactional
    public void saveListing(User tenant, UUID listingId) {
        if (savedListingRepository.existsByTenantIdAndListingId(tenant.getId(), listingId)) {
            return;
        }
        Listing listing = listingRepository.findByIdAndDeletedFalse(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found"));
        savedListingRepository.save(SavedListing.builder().tenant(tenant).listing(listing).build());
    }

    @Transactional
    public void unsaveListing(User tenant, UUID listingId) {
        savedListingRepository.findByTenantIdAndListingId(tenant.getId(), listingId)
                .ifPresent(savedListingRepository::delete);
    }

    @Transactional(readOnly = true)
    public List<ListingSummaryResponse> getSaved(User tenant) {
        return savedListingRepository.findByTenantIdOrderBySavedAtDesc(tenant.getId()).stream()
                .map(SavedListing::getListing)
                .map(l -> listingService.toSummary(l, null))
                .toList();
    }

    @Transactional
    public void recordView(User tenant, UUID listingId) {
        Listing listing = listingRepository.findByIdAndDeletedFalse(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found"));
        RecentlyViewed viewed = recentlyViewedRepository.findByTenantIdAndListingId(tenant.getId(), listingId)
                .orElseGet(() -> RecentlyViewed.builder().tenant(tenant).listing(listing).build());
        viewed.setViewedAt(Instant.now());
        recentlyViewedRepository.save(viewed);
    }

    @Transactional(readOnly = true)
    public List<ListingSummaryResponse> getRecentlyViewed(User tenant) {
        return recentlyViewedRepository.findTop10ByTenantIdOrderByViewedAtDesc(tenant.getId()).stream()
                .map(RecentlyViewed::getListing)
                .map(l -> listingService.toSummary(l, null))
                .toList();
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value;
    }
}
