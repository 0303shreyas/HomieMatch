package com.homiematch.repository;

import com.homiematch.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmailIgnoreCaseAndDeletedFalse(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByDeletedFalse();
    long countByRoleAndDeletedFalse(com.homiematch.enums.Role role);

    @Query("select u from User u where u.deleted = false and " +
           "(lower(u.fullName) like lower(concat('%', :term, '%')) or lower(u.email) like lower(concat('%', :term, '%')))")
    org.springframework.data.domain.Page<User> search(String term, org.springframework.data.domain.Pageable pageable);
}
