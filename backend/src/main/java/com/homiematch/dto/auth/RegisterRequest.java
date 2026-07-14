package com.homiematch.dto.auth;

import com.homiematch.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Full name is required") @Size(max = 120) String fullName,

        @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") String email,

        @NotBlank(message = "Password is required")
        @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,}$",
                message = "Password must be at least 8 characters and include an uppercase letter, a lowercase letter, and a number"
        )
        String password,

        @NotNull(message = "Role is required") Role role,

        String phoneNumber
) {}
