package com.agrisync.repository;

import com.agrisync.entity.Booking;
import com.agrisync.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByReferenceNumber(String referenceNumber);
    Optional<Booking> findByIdempotencyKey(String idempotencyKey);
    List<Booking> findByFarmerIdOrderByCreatedAtDesc(Long farmerId);
    List<Booking> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    List<Booking> findAllByOrderByCreatedAtDesc();
    List<Booking> findByStatusAndExpiresAtBefore(BookingStatus status, LocalDateTime now);
    long countByStatus(BookingStatus status);
    long countByFarmerIdAndStatus(Long farmerId, BookingStatus status);
    long countByOwnerIdAndStatus(Long ownerId, BookingStatus status);

    @Query("""
            SELECT COUNT(b) > 0 FROM Booking b
            WHERE b.machinery.id = :machineryId
              AND b.status IN :activeStatuses
              AND b.startTime < :endTime
              AND b.endTime > :startTime
            """)
    boolean existsOverlappingBooking(
            @Param("machineryId") Long machineryId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("activeStatuses") Collection<BookingStatus> activeStatuses);

    @Query("SELECT b.machinery.category.name, COUNT(b) FROM Booking b GROUP BY b.machinery.category.name ORDER BY COUNT(b) DESC")
    List<Object[]> countBookingsByCategory();

    @Query("SELECT b.machinery.district.name, COUNT(b) FROM Booking b GROUP BY b.machinery.district.name ORDER BY COUNT(b) DESC")
    List<Object[]> countBookingsByDistrict();
}
