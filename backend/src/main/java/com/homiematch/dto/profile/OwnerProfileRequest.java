package com.homiematch.dto.profile;

import jakarta.validation.constraints.Size;

public record OwnerProfileRequest(
        @Size(max = 1000) String bio,
        String fullName,
        String phoneNumber
) {}
