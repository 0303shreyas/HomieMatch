package com.homiematch.repository;

import com.homiematch.entity.CompatibilityScore;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CompatibilityScoreRepository extends JpaRepository<CompatibilityScore, UUID> {
    Optional<CompatibilityScore> findByTenantIdAndListingId(UUID tenantId, UUID listingId);
    List<CompatibilityScore> findByTenantIdAndListingIdIn(UUID tenantId, List<UUID> listingIds);
    List<CompatibilityScore> findByListingIdIn(List<UUID> listingIds);
}
