package com.homiematch.service;

import com.homiematch.dto.admin.ListingAdminResponse;
import com.homiematch.dto.admin.UserAdminResponse;
import com.homiematch.entity.Listing;
import com.homiematch.entity.User;
import com.homiematch.enums.Role;
import com.homiematch.exception.BadRequestException;
import com.homiematch.exception.ResourceNotFoundException;
import com.homiematch.repository.ListingRepository;
import com.homiematch.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Module 10 - Admin Management: user moderation, listing moderation, platform oversight. */
@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final ActivityLogService activityLogService;

    public Page<UserAdminResponse> getUsers(String search, Pageable pageable) {
        Page<User> page = (search == null || search.isBlank())
                ? userRepository.findAll(pageable)
                : userRepository.search(search, pageable);
        return page.map(u -> new UserAdminResponse(u.getId(), u.getFullName(), u.getEmail(), u.getRole(), u.isEnabled(), u.getCreatedAt()));
    }

    @Transactional
    public void disableUser(User admin, UUID userId) {
        User user = getUser(userId);
        if (user.getRole() == Role.ADMIN) {
            throw new BadRequestException("Admin accounts cannot be disabled");
        }
        user.setEnabled(false);
        userRepository.save(user);
        activityLogService.log(admin, "USER_DISABLED", admin.getFullName() + " disabled account " + user.getEmail());
    }

    @Transactional
    public void enableUser(User admin, UUID userId) {
        User user = getUser(userId);
        user.setEnabled(true);
        userRepository.save(user);
        activityLogService.log(admin, "USER_ENABLED", admin.getFullName() + " re-enabled account " + user.getEmail());
    }

    @Transactional
    public void deleteUser(User admin, UUID userId) {
        User user = getUser(userId);
        if (user.getRole() == Role.ADMIN) {
            throw new BadRequestException("Admin accounts cannot be deleted");
        }
        user.setDeleted(true);
        user.setEnabled(false);
        userRepository.save(user);
        activityLogService.log(admin, "USER_DELETED", admin.getFullName() + " deleted account " + user.getEmail());
    }

    public Page<ListingAdminResponse> getListings(String search, Pageable pageable) {
        return listingRepository.searchForAdmin(search, pageable)
                .map(l -> new ListingAdminResponse(l.getId(), l.getTitle(), l.getOwner().getFullName(),
                        l.getCity(), l.getMonthlyRent(), l.getStatus(), l.isDeleted(), l.getCreatedAt()));
    }

    @Transactional
    public void removeListing(User admin, UUID listingId) {
        Listing listing = getListing(listingId);
        listing.setDeleted(true);
        listingRepository.save(listing);
        activityLogService.log(admin, "LISTING_REMOVED", admin.getFullName() + " removed listing \"" + listing.getTitle() + "\"");
    }

    @Transactional
    public void restoreListing(User admin, UUID listingId) {
        Listing listing = getListing(listingId);
        listing.setDeleted(false);
        listingRepository.save(listing);
        activityLogService.log(admin, "LISTING_RESTORED", admin.getFullName() + " restored listing \"" + listing.getTitle() + "\"");
    }

    private User getUser(UUID userId) {
        return userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private Listing getListing(UUID listingId) {
        return listingRepository.findById(listingId).orElseThrow(() -> new ResourceNotFoundException("Listing not found"));
    }
}
