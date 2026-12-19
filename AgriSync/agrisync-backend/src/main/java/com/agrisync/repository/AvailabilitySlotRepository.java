package com.agrisync.repository;

import com.agrisync.entity.AvailabilitySlot;
import com.agrisync.entity.SlotType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface AvailabilitySlotRepository extends JpaRepository<AvailabilitySlot, Long> {
    List<AvailabilitySlot> findByMachineryIdAndEndTimeAfterOrderByStartTimeAsc(Long machineryId, LocalDateTime after);
    List<AvailabilitySlot> findByBookingId(Long bookingId);

    @Query("""
            SELECT s FROM AvailabilitySlot s
            WHERE s.machinery.id = :machineryId
              AND s.slotType IN :blockingTypes
              AND s.startTime < :endTime
              AND s.endTime > :startTime
            """)
    List<AvailabilitySlot> findOverlappingBlockingSlots(
            @Param("machineryId") Long machineryId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("blockingTypes") List<SlotType> blockingTypes);
}
