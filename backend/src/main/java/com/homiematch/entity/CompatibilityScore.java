package com.homiematch.entity;

import com.homiematch.enums.MatchCategory;
import com.homiematch.enums.ScoringEngine;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Cached tenant <-> listing compatibility result. Regenerated only when the
 * source tenant profile or listing has changed since the last computation
 * (see the snapshot timestamps below), avoiding unnecessary AI calls.
 */
@Entity
@Table(name = "compatibility_scores",
       uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "listing_id"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompatibilityScore {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private User tenant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "listing_id", nullable = false)
    private Listing listing;

    @Column(nullable = false)
    private int score;

    @Column(nullable = false, length = 1000)
    private String explanation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private MatchCategory matchCategory;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private ScoringEngine engineUsed;

    /** Snapshot of TenantProfile.updatedAt used at computation time, for staleness checks. */
    private Instant tenantProfileVersion;

    /** Snapshot of Listing.updatedAt used at computation time, for staleness checks. */
    private Instant listingVersion;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
