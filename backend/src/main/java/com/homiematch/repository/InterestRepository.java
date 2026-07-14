package com.homiematch.repository;

import com.homiematch.entity.Interest;
import com.homiematch.enums.InterestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InterestRepository extends JpaRepository<Interest, UUID> {

    List<Interest> findByTenantIdOrderByCreatedAtDesc(UUID tenantId);

    List<Interest> findByOwnerIdOrderByCreatedAtDesc(UUID ownerId);

    Optional<Interest> findByTenantIdAndListingIdAndStatusIn(UUID tenantId, UUID listingId, List<InterestStatus> statuses);

    List<Interest> findByListingIdAndStatusIn(UUID listingId, List<InterestStatus> statuses);

    long countByOwnerIdAndStatus(UUID ownerId, InterestStatus status);

    long countByStatus(InterestStatus status);

    long countByTenantId(UUID tenantId);

    boolean existsByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByIdAndOwnerId(UUID id, UUID ownerId);
}
