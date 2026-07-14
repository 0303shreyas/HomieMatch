package com.homiematch.service;

import com.homiematch.entity.Listing;
import com.homiematch.entity.TenantProfile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Deterministic fallback compatibility engine (module 5). Used automatically
 * whenever the Gemini API is unavailable, times out, or returns malformed
 * output, so tenants always get a score.
 *
 * Scoring breakdown (matches the assignment's rule-based spec):
 *   Budget match    - up to 40 points
 *   Location match  - up to 40 points
 *   Move-in date    - up to 20 points
 */
@Component
public class RuleBasedScoringEngine {

    public record RuleResult(int score, String explanation) {}

    public RuleResult score(TenantProfile tenant, Listing listing) {
        int budgetPoints = scoreBudget(tenant, listing);
        int locationPoints = scoreLocation(tenant, listing);
        int movePoints = scoreMoveInDate(tenant, listing);

        int total = Math.min(100, budgetPoints + locationPoints + movePoints);

        String explanation = String.format(
                "Rule-based estimate: budget fit contributed %d/40, location fit %d/40, and move-in date alignment %d/20.",
                budgetPoints, locationPoints, movePoints
        );
        return new RuleResult(total, explanation);
    }

    private int scoreBudget(TenantProfile tenant, Listing listing) {
        if (tenant.getBudgetMin() == null || tenant.getBudgetMax() == null || listing.getMonthlyRent() == null) {
            return 20; // neutral score when data is incomplete
        }
        BigDecimal rent = listing.getMonthlyRent();
        if (rent.compareTo(tenant.getBudgetMin()) >= 0 && rent.compareTo(tenant.getBudgetMax()) <= 0) {
            return 40;
        }
        BigDecimal budgetMax = tenant.getBudgetMax();
        BigDecimal overBy = rent.subtract(budgetMax);
        if (overBy.signum() <= 0) {
            return 40; // under the minimum is still comfortably affordable
        }
        double percentOver = overBy.divide(budgetMax, 4, java.math.RoundingMode.HALF_UP).doubleValue();
        if (percentOver <= 0.10) return 28;
        if (percentOver <= 0.25) return 14;
        return 0;
    }

    private int scoreLocation(TenantProfile tenant, Listing listing) {
        String preferred = tenant.getPreferredLocation();
        if (preferred == null || preferred.isBlank()) {
            return 20;
        }
        String preferredLower = preferred.toLowerCase().trim();
        String cityLower = listing.getCity() == null ? "" : listing.getCity().toLowerCase();
        String areaLower = listing.getArea() == null ? "" : listing.getArea().toLowerCase();

        if (areaLower.contains(preferredLower) || preferredLower.contains(areaLower) && !areaLower.isBlank()) {
            return 40;
        }
        if (cityLower.contains(preferredLower) || preferredLower.contains(cityLower) && !cityLower.isBlank()) {
            return 24;
        }
        return 0;
    }

    private int scoreMoveInDate(TenantProfile tenant, Listing listing) {
        if (tenant.getPreferredMoveInDate() == null || listing.getAvailableFrom() == null) {
            return 10;
        }
        LocalDate preferred = tenant.getPreferredMoveInDate();
        LocalDate available = listing.getAvailableFrom();
        long daysApart = Math.abs(ChronoUnit.DAYS.between(preferred, available));

        if (daysApart <= 7) return 20;
        if (daysApart <= 30) return 12;
        if (daysApart <= 60) return 6;
        return 0;
    }
}
