package com.agrisync.repository;

import com.agrisync.entity.OwnerProfile;
import com.agrisync.entity.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OwnerProfileRepository extends JpaRepository<OwnerProfile, Long> {
    Optional<OwnerProfile> findByUserId(Long userId);
    List<OwnerProfile> findByVerificationStatusOrderByCreatedAtDesc(VerificationStatus status);
    long countByVerificationStatus(VerificationStatus status);
}
