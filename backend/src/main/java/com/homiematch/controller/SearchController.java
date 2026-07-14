package com.homiematch.controller;

import com.homiematch.dto.common.PageResponse;
import com.homiematch.dto.listing.ListingSummaryResponse;
import com.homiematch.enums.FurnishingStatus;
import com.homiematch.enums.GenderPreference;
import com.homiematch.enums.RoomType;
import com.homiematch.enums.SortOption;
import com.homiematch.security.CustomUserPrincipal;
import com.homiematch.service.SearchService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
@Tag(name = "Discovery & Search", description = "Browse, filter, sort, saved & recently viewed listings (module 4)")
public class SearchController {

    private final SearchService searchService;

    @GetMapping("/listings")
    public ResponseEntity<PageResponse<ListingSummaryResponse>> search(
            @AuthenticationPrincipal(errorOnInvalidType = false) CustomUserPrincipal principal,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) BigDecimal minBudget,
            @RequestParam(required = false) BigDecimal maxBudget,
            @RequestParam(required = false) RoomType roomType,
            @RequestParam(required = false) FurnishingStatus furnishingStatus,
            @RequestParam(required = false) GenderPreference gender,
            @RequestParam(required = false) LocalDate availableFrom,
            @RequestParam(required = false, defaultValue = "NEWEST") SortOption sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {

        var tenant = (principal != null && principal.getUser().getRole() == com.homiematch.enums.Role.TENANT) ? principal.getUser() : null;

        return ResponseEntity.ok(searchService.search(
                tenant, keyword, city, minBudget, maxBudget, roomType, furnishingStatus, gender, availableFrom, sort, page, size));
    }

    @PostMapping("/saved/{listingId}")
    public ResponseEntity<Void> save(@AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable UUID listingId) {
        searchService.saveListing(principal.getUser(), listingId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/saved/{listingId}")
    public ResponseEntity<Void> unsave(@AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable UUID listingId) {
        searchService.unsaveListing(principal.getUser(), listingId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/saved")
    public ResponseEntity<List<ListingSummaryResponse>> saved(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(searchService.getSaved(principal.getUser()));
    }

    @GetMapping("/recently-viewed")
    public ResponseEntity<List<ListingSummaryResponse>> recentlyViewed(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(searchService.getRecentlyViewed(principal.getUser()));
    }
}
