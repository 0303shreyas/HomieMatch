package com.homiematch.service;

import com.homiematch.dto.auth.AuthResponse;
import com.homiematch.dto.auth.LoginRequest;
import com.homiematch.dto.auth.RegisterRequest;
import com.homiematch.entity.RefreshToken;
import com.homiematch.entity.User;
import com.homiematch.enums.Role;
import com.homiematch.exception.AccountDisabledException;
import com.homiematch.exception.BadRequestException;
import com.homiematch.exception.DuplicateResourceException;
import com.homiematch.repository.RefreshTokenRepository;
import com.homiematch.repository.UserRepository;
import com.homiematch.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Module 1 - Authentication & Authorization: registration, login, JWT +
 * refresh token issuance, logout, and the validations called out in the
 * assignment (password strength, email uniqueness, account status).
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final ActivityLogService activityLogService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (request.role() == Role.ADMIN) {
            throw new BadRequestException("Admin accounts cannot be created through public registration");
        }
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateResourceException("An account with this email already exists");
        }

        User user = User.builder()
                .fullName(request.fullName())
                .email(request.email().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(request.role())
                .phoneNumber(request.phoneNumber())
                .enabled(true)
                .build();
        user = userRepository.save(user);

        activityLogService.log(user, "USER_REGISTERED", user.getEmail() + " registered as " + user.getRole());

        return issueTokens(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCaseAndDeletedFalse(request.email())
                .orElseThrow(() -> {
                    activityLogService.logSystem("FAILED_LOGIN", "Login attempt for unknown email " + request.email());
                    return new org.springframework.security.authentication.BadCredentialsException("Invalid email or password");
                });

        if (!user.isEnabled()) {
            activityLogService.log(user, "FAILED_LOGIN", "Login rejected: account disabled");
            throw new AccountDisabledException("This account has been disabled. Contact support for help.");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        } catch (Exception ex) {
            activityLogService.log(user, "FAILED_LOGIN", "Incorrect password");
            throw ex;
        }

        activityLogService.log(user, "USER_LOGGED_IN", user.getEmail() + " logged in");
        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refresh(String refreshToken) {
        String hash = jwtService.hashToken(refreshToken);
        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BadRequestException("Refresh token is invalid or has expired"));

        if (stored.isRevoked() || stored.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Refresh token is invalid or has expired");
        }

        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        return issueTokens(stored.getUser());
    }

    @Transactional
    public void logout(String refreshToken) {
        String hash = jwtService.hashToken(refreshToken);
        refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRole().name());
        String rawRefreshToken = jwtService.generateOpaqueRefreshToken();

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(jwtService.hashToken(rawRefreshToken))
                .expiresAt(Instant.now().plusMillis(jwtService.getRefreshTokenExpiryMs()))
                .revoked(false)
                .build();
        refreshTokenRepository.save(refreshToken);

        return new AuthResponse(accessToken, rawRefreshToken, user.getId(), user.getFullName(), user.getEmail(), user.getRole());
    }
}
