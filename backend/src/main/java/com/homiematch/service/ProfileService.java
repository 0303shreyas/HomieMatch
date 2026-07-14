package com.homiematch.service;

import com.homiematch.dto.profile.OwnerProfileRequest;
import com.homiematch.dto.profile.ProfileResponse;
import com.homiematch.dto.profile.TenantProfileRequest;
import com.homiematch.entity.OwnerProfile;
import com.homiematch.entity.TenantProfile;
import com.homiematch.entity.User;
import com.homiematch.enums.Role;
import com.homiematch.exception.BadRequestException;
import com.homiematch.exception.ResourceNotFoundException;
import com.homiematch.repository.OwnerProfileRepository;
import com.homiematch.repository.TenantProfileRepository;
import com.homiematch.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

/** Module 2 - User Profile Management. */
@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final TenantProfileRepository tenantProfileRepository;
    private final OwnerProfileRepository ownerProfileRepository;
    private final FileStorageService fileStorageService;

    public ProfileResponse getMyProfile(User user) {
        return buildResponse(user);
    }

    public ProfileResponse getPublicProfile(UUID userId) {
        User user = userRepository.findById(userId)
                .filter(u -> !u.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return buildResponse(user);
    }

    @Transactional
    public ProfileResponse updateTenantProfile(User user, TenantProfileRequest request) {
        if (user.getRole() != Role.TENANT) {
            throw new BadRequestException("Only tenants have a tenant profile");
        }
        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName());
        }
        if (request.phoneNumber() != null) {
            user.setPhoneNumber(request.phoneNumber());
        }
        userRepository.save(user);

        TenantProfile profile = tenantProfileRepository.findByUserId(user.getId())
                .orElseGet(() -> TenantProfile.builder().user(user).build());

        profile.setOccupation(request.occupation());
        profile.setBio(request.bio());
        profile.setPreferredLocation(request.preferredLocation());
        profile.setBudgetMin(request.budgetMin());
        profile.setBudgetMax(request.budgetMax());
        profile.setPreferredMoveInDate(request.preferredMoveInDate());

        tenantProfileRepository.save(profile);
        return buildResponse(user);
    }

    @Transactional
    public ProfileResponse updateOwnerProfile(User user, OwnerProfileRequest request) {
        if (user.getRole() != Role.OWNER) {
            throw new BadRequestException("Only owners have an owner profile");
        }
        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName());
        }
        if (request.phoneNumber() != null) {
            user.setPhoneNumber(request.phoneNumber());
        }
        userRepository.save(user);

        OwnerProfile profile = ownerProfileRepository.findByUserId(user.getId())
                .orElseGet(() -> OwnerProfile.builder().user(user).build());
        profile.setBio(request.bio());
        ownerProfileRepository.save(profile);

        return buildResponse(user);
    }

    @Transactional
    public ProfileResponse uploadPhoto(User user, MultipartFile file) {
        String url = fileStorageService.store(file, "profiles");
        user.setProfilePhotoUrl(url);
        userRepository.save(user);
        return buildResponse(user);
    }

    private ProfileResponse buildResponse(User user) {
        if (user.getRole() == Role.TENANT) {
            TenantProfile profile = tenantProfileRepository.findByUserId(user.getId()).orElse(null);
            return new ProfileResponse(
                    user.getId(), user.getFullName(), user.getEmail(), user.getPhoneNumber(),
                    user.getProfilePhotoUrl(), user.getRole(),
                    profile != null ? profile.getOccupation() : null,
                    profile != null ? profile.getBio() : null,
                    profile != null ? profile.getPreferredLocation() : null,
                    profile != null ? profile.getBudgetMin() : null,
                    profile != null ? profile.getBudgetMax() : null,
                    profile != null ? profile.getPreferredMoveInDate() : null,
                    profile != null ? profile.completionPercent() : 0
            );
        }
        OwnerProfile profile = ownerProfileRepository.findByUserId(user.getId()).orElse(null);
        return new ProfileResponse(
                user.getId(), user.getFullName(), user.getEmail(), user.getPhoneNumber(),
                user.getProfilePhotoUrl(), user.getRole(),
                null,
                profile != null ? profile.getBio() : null,
                null, null, null, null,
                profile != null ? profile.completionPercent() : 0
        );
    }
}
