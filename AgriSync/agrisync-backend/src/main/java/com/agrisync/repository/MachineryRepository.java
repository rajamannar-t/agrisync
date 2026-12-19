package com.agrisync.repository;

import com.agrisync.entity.ApprovalStatus;
import com.agrisync.entity.AvailabilityStatus;
import com.agrisync.entity.Machinery;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MachineryRepository extends JpaRepository<Machinery, Long>, JpaSpecificationExecutor<Machinery> {
    List<Machinery> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    List<Machinery> findByApprovalStatusOrderByCreatedAtDesc(ApprovalStatus approvalStatus);
    List<Machinery> findByApprovalStatusAndActiveTrueAndAvailabilityStatus(
            ApprovalStatus approvalStatus, AvailabilityStatus availabilityStatus);
    List<Machinery> findByApprovalStatusAndActiveTrue(ApprovalStatus approvalStatus);
    long countByApprovalStatus(ApprovalStatus status);
    long countByOwnerIdAndActiveTrue(Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM Machinery m WHERE m.id = :id")
    Optional<Machinery> findByIdForUpdate(@Param("id") Long id);
}
