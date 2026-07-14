package com.homiematch.dto.interest;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record InterestRequest(@NotNull UUID listingId) {}
