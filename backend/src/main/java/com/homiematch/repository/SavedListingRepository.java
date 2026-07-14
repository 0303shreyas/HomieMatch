package com.homiematch.repository;

import com.homiematch.entity.SavedListing;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SavedListingRepository extends JpaRepository<SavedListing, UUID> {
    List<SavedListing> findByTenantIdOrderBySavedAtDesc(UUID tenantId);
    Optional<SavedListing> findByTenantIdAndListingId(UUID tenantId, UUID listingId);
    boolean existsByTenantIdAndListingId(UUID tenantId, UUID listingId);
}
