package com.homiematch.controller;

import com.homiematch.dto.interest.InterestRequest;
import com.homiematch.dto.interest.InterestResponse;
import com.homiematch.security.CustomUserPrincipal;
import com.homiematch.service.InterestService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/interests")
@RequiredArgsConstructor
@Tag(name = "Interests", description = "Interest requests between tenants and owners (module 6)")
public class InterestController {

    private final InterestService interestService;

    @PostMapping
    public ResponseEntity<InterestResponse> send(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody InterestRequest request) {
        return ResponseEntity.ok(interestService.sendInterest(principal.getUser(), request.listingId()));
    }

    @PostMapping("/{id}/withdraw")
    public ResponseEntity<InterestResponse> withdraw(@AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable UUID id) {
        return ResponseEntity.ok(interestService.withdraw(principal.getUser(), id));
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<InterestResponse> accept(@AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable UUID id) {
        return ResponseEntity.ok(interestService.accept(principal.getUser(), id));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<InterestResponse> reject(@AuthenticationPrincipal CustomUserPrincipal principal, @PathVariable UUID id) {
        return ResponseEntity.ok(interestService.reject(principal.getUser(), id));
    }

    @GetMapping("/sent")
    public ResponseEntity<List<InterestResponse>> sent(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(interestService.getSent(principal.getUser()));
    }

    @GetMapping("/received")
    public ResponseEntity<List<InterestResponse>> received(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(interestService.getReceived(principal.getUser()));
    }
}
