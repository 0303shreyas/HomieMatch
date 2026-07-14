package com.homiematch.controller;

import com.homiematch.dto.listing.ListingAnalyticsResponse;
import com.homiematch.dto.listing.ListingRequest;
import com.homiematch.dto.listing.ListingResponse;
import com.homiematch.dto.listing.ListingSummaryResponse;
import com.homiematch.enums.ListingStatus;
import com.homiematch.security.CustomUserPrincipal;
import com.homiematch.service.ListingService;
import com.homiematch.service.SearchService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/listings")
@RequiredArgsConstructor
@Tag(name = "Listings", description = "Owner listing management (module 3)")
public class ListingController {

    private final ListingService listingService;
    private final SearchService searchService;

    @PostMapping
    public ResponseEntity<ListingResponse> create(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody ListingRequest request) {
        return ResponseEntity.ok(listingService.create(principal.getUser(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ListingResponse> update(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody ListingRequest request) {
        return ResponseEntity.ok(listingService.update(principal.getUser(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable UUID id) {
        listingService.delete(principal.getUser(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/{id}/images", consumes = "multipart/form-data")
    public ResponseEntity<List<String>> uploadImages(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable UUID id,
            @RequestParam("files") List<MultipartFile> files) {
        return ResponseEntity.ok(listingService.addImages(principal.getUser(), id, files));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ListingResponse> updateStatus(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable UUID id,
            @RequestParam ListingStatus status) {
        return ResponseEntity.ok(listingService.updateStatus(principal.getUser(), id, status));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<ListingSummaryResponse>> mine(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(listingService.getMine(principal.getUser()));
    }

    @GetMapping("/{id}/analytics")
    public ResponseEntity<ListingAnalyticsResponse> analytics(
            @AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable UUID id) {
        return ResponseEntity.ok(listingService.getAnalytics(principal.getUser(), id));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ListingResponse> detail(
            @AuthenticationPrincipal(errorOnInvalidType = false) CustomUserPrincipal principal,
            @PathVariable UUID id) {
        var viewer = principal != null ? principal.getUser() : null;
        if (viewer != null && viewer.getRole() == com.homiematch.enums.Role.TENANT) {
            searchService.recordView(viewer, id);
        }
        return ResponseEntity.ok(listingService.getDetail(id, viewer));
    }
}
