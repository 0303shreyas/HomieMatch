package com.homiematch.service;

import com.homiematch.entity.CompatibilityScore;
import com.homiematch.entity.Listing;
import com.homiematch.entity.TenantProfile;
import com.homiematch.entity.User;
import com.homiematch.enums.MatchCategory;
import com.homiematch.enums.ScoringEngine;
import com.homiematch.repository.CompatibilityScoreRepository;
import com.homiematch.repository.TenantProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Module 5 - AI Compatibility Engine.
 *
 * Scores are cached in PostgreSQL and only regenerated when the tenant
 * profile or the listing has changed since the last computation, which keeps
 * the app fast and avoids burning AI quota on unchanged pairs. Gemini is
 * tried first; any failure (timeout, malformed JSON, out-of-range score)
 * falls back transparently to the deterministic rule engine, and the event is
 * logged either way.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CompatibilityService {

    private final CompatibilityScoreRepository compatibilityScoreRepository;
    private final TenantProfileRepository tenantProfileRepository;
    private final GeminiClient geminiClient;
    private final RuleBasedScoringEngine ruleBasedScoringEngine;
    private final ActivityLogService activityLogService;

    /** Returns a cached score if still fresh, otherwise computes and caches a new one. */
    public CompatibilityScore getOrCompute(User tenant, Listing listing) {
        Optional<TenantProfile> profileOpt = tenantProfileRepository.findByUserId(tenant.getId());
        if (profileOpt.isEmpty()) {
            // No profile yet - return a neutral placeholder without persisting it.
            return CompatibilityScore.builder()
                    .tenant(tenant).listing(listing)
                    .score(0)
                    .explanation("Complete your tenant profile to see a compatibility score for this listing.")
                    .matchCategory(MatchCategory.POOR)
                    .engineUsed(ScoringEngine.RULE_BASED)
                    .build();
        }
        TenantProfile profile = profileOpt.get();

        Optional<CompatibilityScore> existing = compatibilityScoreRepository.findByTenantIdAndListingId(tenant.getId(), listing.getId());
        if (existing.isPresent() && isFresh(existing.get(), profile, listing)) {
            return existing.get();
        }

        return computeAndPersist(tenant, profile, listing, existing.orElse(null));
    }

    /** Batch variant used by search results, keyed by listing id. */
    public Map<UUID, CompatibilityScore> getOrComputeBatch(User tenant, List<Listing> listings) {
        return listings.stream().collect(Collectors.toMap(Listing::getId, l -> getOrCompute(tenant, l)));
    }

    private boolean isFresh(CompatibilityScore cached, TenantProfile profile, Listing listing) {
        return cached.getTenantProfileVersion() != null
                && cached.getListingVersion() != null
                && !cached.getTenantProfileVersion().isBefore(profile.getUpdatedAt())
                && !cached.getListingVersion().isBefore(listing.getUpdatedAt());
    }

    private CompatibilityScore computeAndPersist(User tenant, TenantProfile profile, Listing listing, CompatibilityScore existing) {
        int score;
        String explanation;
        ScoringEngine engine;

        String prompt = geminiClient.buildPrompt(summarizeListing(listing), summarizeTenant(profile));
        activityLogService.logSystem("GEMINI_REQUEST", "Requesting compatibility score for tenant " + tenant.getId() + " / listing " + listing.getId());

        Optional<GeminiClient.GeminiResult> aiResult = geminiClient.generateCompatibility(prompt);

        if (aiResult.isPresent()) {
            score = aiResult.get().score();
            explanation = aiResult.get().explanation();
            engine = ScoringEngine.GEMINI;
        } else {
            activityLogService.logSystem("GEMINI_FAILURE", "Gemini unavailable for tenant " + tenant.getId() + " / listing " + listing.getId());
            activityLogService.logSystem("RULE_BASED_FALLBACK_TRIGGERED", "Falling back to rule engine for tenant " + tenant.getId() + " / listing " + listing.getId());
            RuleBasedScoringEngine.RuleResult ruleResult = ruleBasedScoringEngine.score(profile, listing);
            score = ruleResult.score();
            explanation = ruleResult.explanation();
            engine = ScoringEngine.RULE_BASED;
        }

        MatchCategory category = MatchCategory.fromScore(score);

        CompatibilityScore toSave = existing != null ? existing : CompatibilityScore.builder().tenant(tenant).listing(listing).build();
        toSave.setScore(score);
        toSave.setExplanation(explanation);
        toSave.setMatchCategory(category);
        toSave.setEngineUsed(engine);
        toSave.setTenantProfileVersion(profile.getUpdatedAt());
        toSave.setListingVersion(listing.getUpdatedAt());

        return compatibilityScoreRepository.save(toSave);
    }

    private String summarizeListing(Listing listing) {
        return String.format(
                "{ \"city\": \"%s\", \"area\": \"%s\", \"monthlyRent\": %s, \"availableFrom\": \"%s\", \"roomType\": \"%s\" }",
                escape(listing.getCity()), escape(listing.getArea()), listing.getMonthlyRent(),
                listing.getAvailableFrom(), listing.getRoomType()
        );
    }

    private String summarizeTenant(TenantProfile profile) {
        return String.format(
                "{ \"preferredLocation\": \"%s\", \"budgetMin\": %s, \"budgetMax\": %s, \"preferredMoveInDate\": \"%s\" }",
                escape(profile.getPreferredLocation()), profile.getBudgetMin(), profile.getBudgetMax(),
                profile.getPreferredMoveInDate()
        );
    }

    private String escape(String value) {
        return value == null ? "" : value.replace("\"", "'");
    }
}
