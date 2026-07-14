package com.homiematch.dto.profile;

import com.homiematch.enums.Role;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ProfileResponse(
        UUID userId,
        String fullName,
        String email,
        String phoneNumber,
        String profilePhotoUrl,
        Role role,
        String occupation,
        String bio,
        String preferredLocation,
        BigDecimal budgetMin,
        BigDecimal budgetMax,
        LocalDate preferredMoveInDate,
        int profileCompletionPercent
) {}
