package com.homiematch.dto.listing;

import com.homiematch.enums.FurnishingStatus;
import com.homiematch.enums.GenderPreference;
import com.homiematch.enums.RoomType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ListingRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 3000) String description,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal monthlyRent,
        @DecimalMin(value = "0.0") BigDecimal securityDeposit,
        @NotBlank @Size(max = 100) String city,
        @NotBlank @Size(max = 100) String area,
        @NotBlank @Size(max = 300) String fullAddress,
        @NotNull LocalDate availableFrom,
        @NotNull RoomType roomType,
        @NotNull FurnishingStatus furnishingStatus,
        @NotNull GenderPreference preferredTenantGender,
        @NotNull @Min(1) Integer maxOccupancy
) {}
