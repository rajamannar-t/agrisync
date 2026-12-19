package com.agrisync.service;

import com.agrisync.dto.Dto.*;
import com.agrisync.entity.*;
import com.agrisync.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class DashboardService {
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM").withZone(ZoneId.of("Asia/Kolkata"));

    private final BookingRepository bookingRepository;
    private final MachineryRepository machineryRepository;
    private final UserRepository userRepository;
    private final OwnerProfileRepository ownerProfileRepository;
    private final ComplaintRepository complaintRepository;
    private final BookingService bookingService;

    public DashboardService(BookingRepository bookingRepository, MachineryRepository machineryRepository,
                            UserRepository userRepository, OwnerProfileRepository ownerProfileRepository,
                            ComplaintRepository complaintRepository, BookingService bookingService) {
        this.bookingRepository = bookingRepository;
        this.machineryRepository = machineryRepository;
        this.userRepository = userRepository;
        this.ownerProfileRepository = ownerProfileRepository;
        this.complaintRepository = complaintRepository;
        this.bookingService = bookingService;
    }

    @Transactional(readOnly = true)
    public FarmerDashboardDto farmerDashboard(Long farmerId) {
        List<Booking> all = bookingRepository.findByFarmerIdOrderByCreatedAtDesc(farmerId);
        long active = all.stream().filter(b -> EnumSet.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.DISPATCHED, BookingStatus.IN_PROGRESS).contains(b.getStatus())).count();
        long completed = all.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED).count();
        BigDecimal spent = all.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED)
                .map(Booking::getTotalCost).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        BigDecimal savings = all.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED)
                .map(Booking::getEstimatedMarketSavings).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);

        return new FarmerDashboardDto(all.size(), active, completed, spent, savings,
                groupByMonth(all.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED).toList()),
                all.stream().limit(6).map(bookingService::toDto).toList());
    }

    @Transactional(readOnly = true)
    public OwnerDashboardDto ownerDashboard(Long ownerId) {
        List<Machinery> machines = machineryRepository.findByOwnerIdOrderByCreatedAtDesc(ownerId);
        long approved = machines.stream().filter(m -> m.getApprovalStatus() == ApprovalStatus.APPROVED && m.isActive()).count();
        List<Booking> bookings = bookingRepository.findByOwnerIdOrderByCreatedAtDesc(ownerId);
        long pending = bookings.stream().filter(b -> b.getStatus() == BookingStatus.PENDING).count();
        long active = bookings.stream().filter(b -> EnumSet.of(BookingStatus.CONFIRMED, BookingStatus.DISPATCHED, BookingStatus.IN_PROGRESS).contains(b.getStatus())).count();
        long completed = bookings.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED).count();
        BigDecimal earnings = bookings.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED)
                .map(Booking::getTotalCost).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);

        // Utilization = % of approved machines with at least one confirmed/active/completed booking
        long bookedMachines = bookings.stream()
                .filter(b -> EnumSet.of(BookingStatus.CONFIRMED, BookingStatus.DISPATCHED, BookingStatus.IN_PROGRESS, BookingStatus.COMPLETED).contains(b.getStatus()))
                .map(b -> b.getMachinery().getId()).distinct().count();
        BigDecimal utilization = approved == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(bookedMachines * 100.0 / approved).setScale(1, RoundingMode.HALF_UP);

        return new OwnerDashboardDto(machines.size(), approved, pending, active, completed, earnings, utilization,
                groupByMonth(bookings.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED).toList()),
                bookings.stream().limit(6).map(bookingService::toDto).toList());
    }

    @Transactional(readOnly = true)
    public AdminDashboardDto adminDashboard() {
        List<Booking> all = bookingRepository.findAllByOrderByCreatedAtDesc();
        BigDecimal volume = all.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED)
                .map(Booking::getTotalCost).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);

        List<ChartPoint> byDistrict = bookingRepository.countBookingsByDistrict().stream()
                .map(row -> new ChartPoint((String) row[0], BigDecimal.ZERO, ((Number) row[1]).longValue()))
                .toList();
        List<ChartPoint> byCategory = bookingRepository.countBookingsByCategory().stream()
                .map(row -> new ChartPoint((String) row[0], BigDecimal.ZERO, ((Number) row[1]).longValue()))
                .toList();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (BookingStatus st : BookingStatus.values()) {
            byStatus.put(st.name(), bookingRepository.countByStatus(st));
        }

        return new AdminDashboardDto(
                userRepository.countByRole(UserRole.FARMER),
                userRepository.countByRole(UserRole.OWNER),
                ownerProfileRepository.countByVerificationStatus(VerificationStatus.PENDING),
                machineryRepository.count(),
                machineryRepository.countByApprovalStatus(ApprovalStatus.PENDING),
                all.size(),
                complaintRepository.countByStatus(ComplaintStatus.OPEN),
                volume, byDistrict, byCategory, groupByMonth(all), byStatus
        );
    }

    private List<ChartPoint> groupByMonth(List<Booking> bookings) {
        Map<String, BigDecimal> sums = new TreeMap<>();
        Map<String, Long> counts = new TreeMap<>();
        for (Booking b : bookings) {
            String key = MONTH_FMT.format(b.getCreatedAt());
            sums.merge(key, b.getTotalCost(), BigDecimal::add);
            counts.merge(key, 1L, Long::sum);
        }
        return sums.entrySet().stream()
                .map(e -> new ChartPoint(e.getKey(), e.getValue().setScale(2, RoundingMode.HALF_UP), counts.getOrDefault(e.getKey(), 0L)))
                .toList();
    }
}
