package com.homiematch.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "tenant_profiles")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantProfile {

    @Id
    @GeneratedValue
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(length = 120)
    private String occupation;

    @Column(length = 1000)
    private String bio;

    @Column(length = 120)
    private String preferredLocation;

    private BigDecimal budgetMin;

    private BigDecimal budgetMax;

    private LocalDate preferredMoveInDate;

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

    /** Simple completion indicator used by the profile module. */
    @Transient
    public int completionPercent() {
        int total = 5;
        int filled = 0;
        if (occupation != null && !occupation.isBlank()) filled++;
        if (bio != null && !bio.isBlank()) filled++;
        if (preferredLocation != null && !preferredLocation.isBlank()) filled++;
        if (budgetMin != null && budgetMax != null) filled++;
        if (preferredMoveInDate != null) filled++;
        return Math.round((filled / (float) total) * 100);
    }
}
