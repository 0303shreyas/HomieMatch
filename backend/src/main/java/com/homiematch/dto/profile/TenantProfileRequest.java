package com.homiematch.dto.profile;

import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TenantProfileRequest(
        @Size(max = 120) String occupation,
        @Size(max = 1000) String bio,
        @Size(max = 120) String preferredLocation,
        BigDecimal budgetMin,
        BigDecimal budgetMax,
        LocalDate preferredMoveInDate,
        String fullName,
        String phoneNumber
) {}
