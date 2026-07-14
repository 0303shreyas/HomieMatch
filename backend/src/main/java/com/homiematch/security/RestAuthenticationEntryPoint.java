package com.homiematch.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.homiematch.dto.common.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Without this, Spring Security's default entry point returns a bare
 * container error page (no JSON "message" field) for any request that hits
 * a protected endpoint without a valid access token - e.g. an expired JWT.
 * That breaks the frontend's ApiError parsing (it falls back to a generic
 * "Something went wrong" toast) and, because the default response is a 403
 * rather than a 401, it also skips the frontend's automatic refresh-token
 * retry, which only triggers on 401.
 */
@Component
@RequiredArgsConstructor
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException)
            throws java.io.IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ApiError error = new ApiError(
                Instant.now(),
                HttpStatus.UNAUTHORIZED.value(),
                HttpStatus.UNAUTHORIZED.getReasonPhrase(),
                "You must be logged in to do that. Please log in and try again.",
                request.getRequestURI(),
                null
        );
        response.getWriter().write(objectMapper.writeValueAsString(error));
    }
}
