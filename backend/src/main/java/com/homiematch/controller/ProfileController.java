package com.homiematch.controller;

import com.homiematch.dto.profile.OwnerProfileRequest;
import com.homiematch.dto.profile.ProfileResponse;
import com.homiematch.dto.profile.TenantProfileRequest;
import com.homiematch.security.CustomUserPrincipal;
import com.homiematch.service.ProfileService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
@Tag(name = "Profiles", description = "Tenant and owner profile management (module 2)")
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping("/me")
    public ResponseEntity<ProfileResponse> getMyProfile(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(profileService.getMyProfile(principal.getUser()));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<ProfileResponse> getPublicProfile(@PathVariable UUID userId) {
        return ResponseEntity.ok(profileService.getPublicProfile(userId));
    }

    @PutMapping("/tenant")
    public ResponseEntity<ProfileResponse> updateTenantProfile(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody TenantProfileRequest request) {
        return ResponseEntity.ok(profileService.updateTenantProfile(principal.getUser(), request));
    }

    @PutMapping("/owner")
    public ResponseEntity<ProfileResponse> updateOwnerProfile(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody OwnerProfileRequest request) {
        return ResponseEntity.ok(profileService.updateOwnerProfile(principal.getUser(), request));
    }

    @PostMapping(value = "/photo", consumes = "multipart/form-data")
    public ResponseEntity<ProfileResponse> uploadPhoto(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(profileService.uploadPhoto(principal.getUser(), file));
    }
}
