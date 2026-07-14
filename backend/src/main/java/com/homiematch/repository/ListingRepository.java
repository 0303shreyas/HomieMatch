package com.homiematch.repository;

import com.homiematch.entity.Listing;
import com.homiematch.enums.ListingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ListingRepository extends JpaRepository<Listing, UUID> {

    Optional<Listing> findByIdAndDeletedFalse(UUID id);

    List<Listing> findByOwnerIdAndDeletedFalseOrderByCreatedAtDesc(UUID ownerId);

    long countByOwnerIdAndDeletedFalse(UUID ownerId);

    long countByOwnerIdAndStatusAndDeletedFalse(UUID ownerId, ListingStatus status);

    @Query("""
            select l from Listing l where l.deleted = false and l.status = 'ACTIVE'
            and (:keyword is null or lower(l.title) like lower(concat('%', cast(:keyword as string), '%'))
                 or lower(l.description) like lower(concat('%', cast(:keyword as string), '%')))
            and (:city is null or lower(l.city) = lower(cast(:city as string)))
            and (:minBudget is null or l.monthlyRent >= :minBudget)
            and (:maxBudget is null or l.monthlyRent <= :maxBudget)
            and (:roomType is null or l.roomType = :roomType)
            and (:furnishingStatus is null or l.furnishingStatus = :furnishingStatus)
            and (:gender is null or l.preferredTenantGender = :gender or l.preferredTenantGender = 'ANY')
            and (:availableFrom is null or l.availableFrom <= :availableFrom)
            """)
    Page<Listing> search(
            @Param("keyword") String keyword,
            @Param("city") String city,
            @Param("minBudget") java.math.BigDecimal minBudget,
            @Param("maxBudget") java.math.BigDecimal maxBudget,
            @Param("roomType") com.homiematch.enums.RoomType roomType,
            @Param("furnishingStatus") com.homiematch.enums.FurnishingStatus furnishingStatus,
            @Param("gender") com.homiematch.enums.GenderPreference gender,
            @Param("availableFrom") java.time.LocalDate availableFrom,
            Pageable pageable);

    @Query("""
            select l from Listing l where (:keyword is null or lower(l.title) like lower(concat('%', cast(:keyword as string), '%'))
            or lower(l.city) like lower(concat('%', cast(:keyword as string), '%')))
            """)
    Page<Listing> searchForAdmin(@Param("keyword") String keyword, Pageable pageable);

    long countByDeletedFalse();

    long countByStatusAndDeletedFalse(ListingStatus status);
}
