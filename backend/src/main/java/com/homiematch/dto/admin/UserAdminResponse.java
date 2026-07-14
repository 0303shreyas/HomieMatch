package com.homiematch.dto.admin;

import com.homiematch.enums.Role;

import java.time.Instant;
import java.util.UUID;

public record UserAdminResponse(
        UUID id,
        String fullName,
        String email,
        Role role,
        boolean enabled,
        Instant createdAt
) {}
