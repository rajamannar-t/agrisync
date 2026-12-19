package com.agrisync.repository;

import com.agrisync.entity.Complaint;
import com.agrisync.entity.ComplaintStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    List<Complaint> findAllByOrderByCreatedAtDesc();
    List<Complaint> findByReporterIdOrderByCreatedAtDesc(Long reporterId);
    long countByStatus(ComplaintStatus status);
}
