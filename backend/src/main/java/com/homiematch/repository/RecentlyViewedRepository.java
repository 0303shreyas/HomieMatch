package com.homiematch.repository;

import com.homiematch.entity.RecentlyViewed;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RecentlyViewedRepository extends JpaRepository<RecentlyViewed, UUID> {
    List<RecentlyViewed> findTop10ByTenantIdOrderByViewedAtDesc(UUID tenantId);
    Optional<RecentlyViewed> findByTenantIdAndListingId(UUID tenantId, UUID listingId);
}
