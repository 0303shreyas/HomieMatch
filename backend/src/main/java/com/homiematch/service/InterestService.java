package com.homiematch.service;

import com.homiematch.dto.interest.InterestResponse;
import com.homiematch.entity.CompatibilityScore;
import com.homiematch.entity.Interest;
import com.homiematch.entity.Listing;
import com.homiematch.entity.User;
import com.homiematch.enums.InterestStatus;
import com.homiematch.enums.ListingStatus;
import com.homiematch.enums.NotificationType;
import com.homiematch.enums.Role;
import com.homiematch.exception.BadRequestException;
import com.homiematch.exception.DuplicateResourceException;
import com.homiematch.exception.ResourceNotFoundException;
import com.homiematch.exception.UnauthorizedActionException;
import com.homiematch.repository.InterestRepository;
import com.homiematch.repository.ListingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Module 6 - Interest Management: the gate between "browsing" and "chatting".
 * A tenant expresses interest, the owner reviews the compatibility score and
 * accepts or rejects it, and only an ACCEPTED interest unlocks chat (module 7).
 */
@Service
@RequiredArgsConstructor
public class InterestService {

    private final InterestRepository interestRepository;
    private final ListingRepository listingRepository;
    private final CompatibilityService compatibilityService;
    private final NotificationService notificationService;
    private final EmailService emailService;
    private final ActivityLogService activityLogService;

    @Value("${app.ai.high-compatibility-threshold}")
    private int highCompatibilityThreshold;

    @Transactional
    public InterestResponse sendInterest(User tenant, UUID listingId) {
        if (tenant.getRole() != Role.TENANT) {
            throw new BadRequestException("Only tenants can send interest requests");
        }
        Listing listing = listingRepository.findByIdAndDeletedFalse(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found"));
        if (listing.getStatus() != ListingStatus.ACTIVE) {
            throw new BadRequestException("This listing is no longer accepting interest requests");
        }

        boolean duplicate = interestRepository.findByTenantIdAndListingIdAndStatusIn(
                tenant.getId(), listingId, List.of(InterestStatus.PENDING, InterestStatus.ACCEPTED)).isPresent();
        if (duplicate) {
            throw new DuplicateResourceException("You already have an active interest request for this listing");
        }

        CompatibilityScore score = compatibilityService.getOrCompute(tenant, listing);

        Interest interest = Interest.builder()
                .tenant(tenant)
                .listing(listing)
                .owner(listing.getOwner())
                .status(InterestStatus.PENDING)
                .compatibilityScoreSnapshot(score.getScore())
                .build();
        interest = interestRepository.save(interest);

        notificationService.notify(listing.getOwner(), NotificationType.NEW_INTEREST_REQUEST,
                "New interest request",
                tenant.getFullName() + " is interested in \"" + listing.getTitle() + "\" (compatibility " + score.getScore() + "/100)",
                interest.getId());

        if (score.getScore() > highCompatibilityThreshold) {
            emailService.send(listing.getOwner().getEmail(),
                    "A high-compatibility tenant is interested in " + listing.getTitle(),
                    "<p>" + tenant.getFullName() + " (compatibility score " + score.getScore() + "/100) has expressed interest in your listing \""
                            + listing.getTitle() + "\". Log in to HomieMatch AI to review the request.</p>");
        }

        activityLogService.log(tenant, "INTEREST_SENT", tenant.getFullName() + " sent interest for \"" + listing.getTitle() + "\"");
        return toResponse(interest);
    }

    @Transactional
    public InterestResponse withdraw(User tenant, UUID interestId) {
        Interest interest = getOwnedByTenant(tenant, interestId);
        if (interest.getStatus() != InterestStatus.PENDING) {
            throw new BadRequestException("Only pending requests can be withdrawn");
        }
        interest.setStatus(InterestStatus.CANCELLED);
        interestRepository.save(interest);
        return toResponse(interest);
    }

    @Transactional
    public InterestResponse accept(User owner, UUID interestId) {
        Interest interest = getOwnedByOwner(owner, interestId);
        if (interest.getStatus() != InterestStatus.PENDING) {
            throw new BadRequestException("This request has already been resolved");
        }
        interest.setStatus(InterestStatus.ACCEPTED);
        interestRepository.save(interest);

        notificationService.notify(interest.getTenant(), NotificationType.INTEREST_ACCEPTED,
                "Interest accepted",
                owner.getFullName() + " accepted your interest in \"" + interest.getListing().getTitle() + "\". You can now chat.",
                interest.getId());
        emailService.send(interest.getTenant().getEmail(),
                "Your interest in " + interest.getListing().getTitle() + " was accepted",
                "<p>Good news! " + owner.getFullName() + " accepted your interest request for \""
                        + interest.getListing().getTitle() + "\". You can now message them directly on HomieMatch AI.</p>");

        activityLogService.log(owner, "INTEREST_ACCEPTED", owner.getFullName() + " accepted interest from " + interest.getTenant().getFullName());
        return toResponse(interest);
    }

    @Transactional
    public InterestResponse reject(User owner, UUID interestId) {
        Interest interest = getOwnedByOwner(owner, interestId);
        if (interest.getStatus() != InterestStatus.PENDING) {
            throw new BadRequestException("This request has already been resolved");
        }
        interest.setStatus(InterestStatus.REJECTED);
        interestRepository.save(interest);

        notificationService.notify(interest.getTenant(), NotificationType.INTEREST_REJECTED,
                "Interest declined",
                owner.getFullName() + " declined your interest in \"" + interest.getListing().getTitle() + "\".",
                interest.getId());
        emailService.send(interest.getTenant().getEmail(),
                "Update on your interest in " + interest.getListing().getTitle(),
                "<p>" + owner.getFullName() + " declined your interest request for \"" + interest.getListing().getTitle()
                        + "\". Keep browsing - there are plenty of other great matches on HomieMatch AI.</p>");

        activityLogService.log(owner, "INTEREST_REJECTED", owner.getFullName() + " rejected interest from " + interest.getTenant().getFullName());
        return toResponse(interest);
    }

    public List<InterestResponse> getSent(User tenant) {
        return interestRepository.findByTenantIdOrderByCreatedAtDesc(tenant.getId()).stream().map(this::toResponse).toList();
    }

    public List<InterestResponse> getReceived(User owner) {
        return interestRepository.findByOwnerIdOrderByCreatedAtDesc(owner.getId()).stream().map(this::toResponse).toList();
    }

    private Interest getOwnedByTenant(User tenant, UUID interestId) {
        Interest interest = interestRepository.findById(interestId)
                .orElseThrow(() -> new ResourceNotFoundException("Interest request not found"));
        if (!interest.getTenant().getId().equals(tenant.getId())) {
            throw new UnauthorizedActionException("This isn't your interest request");
        }
        return interest;
    }

    private Interest getOwnedByOwner(User owner, UUID interestId) {
        Interest interest = interestRepository.findById(interestId)
                .orElseThrow(() -> new ResourceNotFoundException("Interest request not found"));
        if (!interest.getOwner().getId().equals(owner.getId())) {
            throw new UnauthorizedActionException("This isn't your listing's interest request");
        }
        return interest;
    }

    private InterestResponse toResponse(Interest interest) {
        return new InterestResponse(
                interest.getId(), interest.getListing().getId(), interest.getListing().getTitle(),
                interest.getTenant().getId(), interest.getTenant().getFullName(),
                interest.getOwner().getId(), interest.getOwner().getFullName(),
                interest.getStatus(), interest.getCompatibilityScoreSnapshot(), interest.getCreatedAt()
        );
    }
}
