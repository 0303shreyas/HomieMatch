package com.homiematch.dto.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ChatMessageRequest(
        UUID interestId,
        @NotBlank @Size(max = 2000) String content
) {}
