package com.homiematch.dto.auth;

import com.homiematch.enums.Role;

import java.util.UUID;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        UUID userId,
        String fullName,
        String email,
        Role role
) {}
