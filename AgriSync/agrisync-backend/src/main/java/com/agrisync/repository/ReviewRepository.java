package com.agrisync.repository;

import com.agrisync.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    boolean existsByBookingId(Long bookingId);
    List<Review> findByMachineryIdOrderByCreatedAtDesc(Long machineryId);
    List<Review> findByMachineryOwnerIdOrderByCreatedAtDesc(Long ownerId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.machinery.id = :machineryId")
    BigDecimal calculateAverageRating(@Param("machineryId") Long machineryId);

    long countByMachineryId(Long machineryId);
}
