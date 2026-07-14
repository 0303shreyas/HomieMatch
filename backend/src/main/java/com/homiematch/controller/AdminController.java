package com.homiematch.controller;

import com.homiematch.dto.admin.ListingAdminResponse;
import com.homiematch.dto.admin.UserAdminResponse;
import com.homiematch.dto.common.PageResponse;
import com.homiematch.security.CustomUserPrincipal;
import com.homiematch.service.AdminService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Module 10 - Admin Management. Every endpoint here is already gated to ROLE_ADMIN in SecurityConfig. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Tag(name = "Admin", description = "Platform administration: users, listings, moderation (module 10)")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/users")
    public ResponseEntity<PageResponse<UserAdminResponse>> users(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(PageResponse.of(adminService.getUsers(search, PageRequest.of(page, size))));
    }

    @PostMapping("/users/{id}/disable")
    public ResponseEntity<Void> disableUser(@AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable UUID id) {
        adminService.disableUser(principal.getUser(), id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/users/{id}/enable")
    public ResponseEntity<Void> enableUser(@AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable UUID id) {
        adminService.enableUser(principal.getUser(), id);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(@AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable UUID id) {
        adminService.deleteUser(principal.getUser(), id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/listings")
    public ResponseEntity<PageResponse<ListingAdminResponse>> listings(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(PageResponse.of(adminService.getListings(search, PageRequest.of(page, size))));
    }

    @DeleteMapping("/listings/{id}")
    public ResponseEntity<Void> removeListing(@AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable UUID id) {
        adminService.removeListing(principal.getUser(), id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/listings/{id}/restore")
    public ResponseEntity<Void> restoreListing(@AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable UUID id) {
        adminService.restoreListing(principal.getUser(), id);
        return ResponseEntity.ok().build();
    }
}
