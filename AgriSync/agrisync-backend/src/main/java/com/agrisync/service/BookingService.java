package com.agrisync.service;

import com.agrisync.dto.Dto.*;
import com.agrisync.entity.*;
import com.agrisync.exception.BadRequestException;
import com.agrisync.exception.ConflictException;
import com.agrisync.exception.ForbiddenException;
import com.agrisync.exception.ResourceNotFoundException;
import com.agrisync.integration.RoutingService;
import com.agrisync.optimization.CostCalculationService;
import com.agrisync.optimization.RecommendationService;
import com.agrisync.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class BookingService {
    private static final Map<BookingStatus, Set<BookingStatus>> ALLOWED_TRANSITIONS = Map.of(
            BookingStatus.PENDING, Set.of(BookingStatus.CONFIRMED, BookingStatus.REJECTED, BookingStatus.CANCELLED, BookingStatus.EXPIRED),
            BookingStatus.CONFIRMED, Set.of(BookingStatus.DISPATCHED, BookingStatus.CANCELLED),
            BookingStatus.DISPATCHED, Set.of(BookingStatus.IN_PROGRESS, BookingStatus.CANCELLED),
            BookingStatus.IN_PROGRESS, Set.of(BookingStatus.COMPLETED),
            BookingStatus.COMPLETED, Set.of(),
            BookingStatus.REJECTED, Set.of(),
            BookingStatus.CANCELLED, Set.of(),
            BookingStatus.EXPIRED, Set.of()
    );

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String REF_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final BookingRepository bookingRepository;
    private final MachineryRepository machineryRepository;
    private final AvailabilitySlotRepository slotRepository;
    private final AgriculturalActivityRepository activityRepository;
    private final PaymentRepository paymentRepository;
    private final ReviewRepository reviewRepository;
    private final RoutingService routingService;
    private final CostCalculationService costService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final int pendingExpiryHours;
    private final int freeCancellationHours;

    public BookingService(
            BookingRepository bookingRepository,
            MachineryRepository machineryRepository,
            AvailabilitySlotRepository slotRepository,
            AgriculturalActivityRepository activityRepository,
            PaymentRepository paymentRepository,
            ReviewRepository reviewRepository,
            RoutingService routingService,
            CostCalculationService costService,
            NotificationService notificationService,
            AuditLogService auditLogService,
            @Value("${agrisync.booking.pending-expiry-hours:24}") int pendingExpiryHours,
            @Value("${agrisync.booking.free-cancellation-hours:12}") int freeCancellationHours) {
        this.bookingRepository = bookingRepository;
        this.machineryRepository = machineryRepository;
        this.slotRepository = slotRepository;
        this.activityRepository = activityRepository;
        this.paymentRepository = paymentRepository;
        this.reviewRepository = reviewRepository;
        this.routingService = routingService;
        this.costService = costService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.pendingExpiryHours = pendingExpiryHours;
        this.freeCancellationHours = freeCancellationHours;
    }

    @Transactional
    public BookingDto createBooking(User farmer, CreateBookingRequest req, String headerIdempotencyKey) {
        if (farmer.getRole() != UserRole.FARMER) {
            throw new ForbiddenException("Only farmers can create individual rental bookings.");
        }
        String idemKey = (headerIdempotencyKey != null && !headerIdempotencyKey.isBlank())
                ? headerIdempotencyKey.trim()
                : (req.idempotencyKey() != null && !req.idempotencyKey().isBlank() ? req.idempotencyKey().trim() : null);
        if (idemKey != null) {
            Optional<Booking> existing = bookingRepository.findByIdempotencyKey(idemKey);
            if (existing.isPresent()) {
                return toDto(existing.get());
            }
        }

        if (!req.endTime().isAfter(req.startTime())) {
            throw new BadRequestException("End time must be after start time.");
        }
        if (req.startTime().isBefore(LocalDateTime.now().minusMinutes(5))) {
            throw new BadRequestException("Booking start time cannot be in the past.");
        }

        // PESSIMISTIC_WRITE lock serializes concurrent bookings for the same machine in MySQL
        Machinery machinery = machineryRepository.findByIdForUpdate(req.machineryId())
                .orElseThrow(() -> new ResourceNotFoundException("Machinery not found."));

        if (!machinery.isActive() || machinery.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new BadRequestException("This machinery is not approved or currently inactive.");
        }
        if (machinery.getAvailabilityStatus() != AvailabilityStatus.AVAILABLE) {
            throw new ConflictException("This machinery is currently marked " + machinery.getAvailabilityStatus() + ".");
        }
        if (machinery.getOwner().getId().equals(farmer.getId())) {
            throw new BadRequestException("You cannot book your own machinery.");
        }

        boolean overlap = bookingRepository.existsOverlappingBooking(
                machinery.getId(), req.startTime(), req.endTime(), RecommendationService.BLOCKING_BOOKING_STATUSES);
        boolean slotConflict = !slotRepository.findOverlappingBlockingSlots(
                machinery.getId(), req.startTime(), req.endTime(), RecommendationService.BLOCKING_SLOT_TYPES).isEmpty();
        if (overlap || slotConflict) {
            throw new ConflictException("This machinery is already booked or blocked for maintenance during the selected time window.");
        }

        BigDecimal inferredHours = req.durationHours() != null
                ? req.durationHours()
                : BigDecimal.valueOf(Math.max(0.5, Duration.between(req.startTime(), req.endTime()).toMinutes() / 60.0))
                        .setScale(2, RoundingMode.HALF_UP);
        BigDecimal inferredDays = req.durationDays() != null
                ? req.durationDays()
                : inferredHours.divide(BigDecimal.valueOf(8), 2, RoundingMode.HALF_UP).max(new BigDecimal("0.50"));

        RouteEstimateResponse route = routingService.estimateRoute(
                machinery.getLatitude(), machinery.getLongitude(), req.farmLatitude(), req.farmLongitude());
        CostBreakdownDto cost = costService.calculate(
                machinery, route, inferredHours, inferredDays, req.landSizeAcres(), BigDecimal.ZERO);

        AgriculturalActivity activity = req.activityId() != null
                ? activityRepository.findById(req.activityId()).orElse(null)
                : null;

        Booking b = new Booking();
        b.setReferenceNumber(generateReference());
        b.setFarmer(farmer);
        b.setOwner(machinery.getOwner());
        b.setMachinery(machinery);
        b.setActivity(activity);
        b.setStartTime(req.startTime());
        b.setEndTime(req.endTime());
        b.setDurationHours(inferredHours);
        b.setDurationDays(inferredDays);
        b.setLandSizeAcres(req.landSizeAcres());

        // Snapshot confirmed prices so future rate edits never alter historical bookings
        b.setPricingTypeSnapshot(machinery.getPricingType());
        b.setUnitPriceSnapshot(cost.unitPrice());
        b.setTransportRatePerKmSnapshot(cost.transportChargePerKm());
        b.setTransportBillingModeSnapshot(cost.transportBillingMode());
        b.setOperatorIncludedSnapshot(machinery.isOperatorIncluded());
        b.setFuelIncludedSnapshot(machinery.isFuelIncluded());
        b.setDistanceKm(cost.roadDistanceKm());
        b.setBillableDistanceKm(cost.billableDistanceKm());
        b.setDistanceIsApproximate(cost.distanceIsApproximate());
        b.setRoutingProvider(cost.routingProvider());
        b.setBaseCost(cost.baseCost());
        b.setTransportCost(cost.transportCost());
        b.setAdditionalCharges(cost.additionalCharges());
        b.setTotalCost(cost.totalCost());
        b.setEstimatedMarketSavings(computeSavingsAgainstCategoryAverage(machinery, cost));
        b.setFarmLatitude(req.farmLatitude());
        b.setFarmLongitude(req.farmLongitude());
        b.setFarmAddress(req.farmAddress().trim());
        b.setPaymentMethod(req.paymentMethod());
        b.setStatus(BookingStatus.PENDING);
        b.setFarmerNotes(req.farmerNotes());
        b.setIdempotencyKey(idemKey);
        b.setExpiresAt(LocalDateTime.now().plusHours(pendingExpiryHours));
        b = bookingRepository.save(b);

        AvailabilitySlot slot = new AvailabilitySlot();
        slot.setMachinery(machinery);
        slot.setStartTime(req.startTime());
        slot.setEndTime(req.endTime());
        slot.setSlotType(SlotType.BOOKED);
        slot.setReason("Booking " + b.getReferenceNumber());
        slot.setBooking(b);
        slotRepository.save(slot);

        Payment payment = new Payment();
        payment.setBooking(b);
        payment.setTransactionReference("TXN-" + b.getReferenceNumber());
        payment.setMethod(req.paymentMethod());
        payment.setAmount(b.getTotalCost());
        payment.setStatus(PaymentStatus.PENDING);
        payment.setSimulated(true);
        payment.setNotes(req.paymentMethod() == PaymentMethod.SIMULATED_UPI
                ? "Simulated UPI payment (no real bank gateway)"
                : "Cash on service payment pending completion");
        paymentRepository.save(payment);

        notificationService.notify(machinery.getOwner(),
                "New booking request " + b.getReferenceNumber(),
                farmer.getFullName() + " requested " + machinery.getName() + " for Rs. " + b.getTotalCost() + ".",
                "BOOKING_REQUESTED", "BOOKING", b.getId());
        notificationService.notify(farmer,
                "Booking submitted " + b.getReferenceNumber(),
                "Your request for " + machinery.getName() + " is awaiting owner confirmation.",
                "BOOKING_SUBMITTED", "BOOKING", b.getId());
        auditLogService.record(farmer, "BOOKING_CREATE", "BOOKING", b.getId(), b.getReferenceNumber());
        return toDto(b);
    }

    @Transactional(readOnly = true)
    public List<BookingDto> listForUser(User user) {
        List<Booking> bookings = switch (user.getRole()) {
            case FARMER -> bookingRepository.findByFarmerIdOrderByCreatedAtDesc(user.getId());
            case OWNER -> bookingRepository.findByOwnerIdOrderByCreatedAtDesc(user.getId());
            case ADMIN -> bookingRepository.findAllByOrderByCreatedAtDesc();
        };
        return bookings.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public BookingDto getById(User user, Long id) {
        Booking b = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
        ensureAccess(user, b);
        return toDto(b);
    }

    @Transactional
    public BookingDto updateStatus(User actor, Long id, BookingStatusUpdateRequest req) {
        Booking b = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
        if (actor.getRole() == UserRole.FARMER) {
            throw new ForbiddenException("Farmers can only cancel bookings via the cancel endpoint.");
        }
        if (actor.getRole() == UserRole.OWNER && !b.getOwner().getId().equals(actor.getId())) {
            throw new ForbiddenException("You can only update status for your own machinery bookings.");
        }

        BookingStatus target = req.status();
        validateTransition(b.getStatus(), target);

        b.setStatus(target);
        if (req.notes() != null && !req.notes().isBlank()) {
            b.setOwnerNotes(req.notes().trim());
        }
        bookingRepository.save(b);

        if (target == BookingStatus.REJECTED || target == BookingStatus.EXPIRED || target == BookingStatus.CANCELLED) {
            releaseBookingSlots(b);
        }
        if (target == BookingStatus.COMPLETED) {
            paymentRepository.findByBookingId(b.getId()).ifPresent(p -> {
                if (p.getMethod() == PaymentMethod.CASH_ON_SERVICE && p.getStatus() == PaymentStatus.PENDING) {
                    p.setStatus(PaymentStatus.COMPLETED);
                    p.setPaidAt(java.time.Instant.now());
                    paymentRepository.save(p);
                }
            });
        }

        notificationService.notify(b.getFarmer(),
                "Booking " + b.getReferenceNumber() + " " + target.name(),
                "Status updated to " + target.name() + " for " + b.getMachinery().getName() + ".",
                "BOOKING_" + target.name(), "BOOKING", b.getId());
        auditLogService.record(actor, "BOOKING_STATUS_" + target.name(), "BOOKING", b.getId(), req.notes());
        return toDto(b);
    }

    @Transactional
    public BookingDto cancelBooking(User actor, Long id, CancelBookingRequest req) {
        Booking b = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
        ensureAccess(actor, b);
        validateTransition(b.getStatus(), BookingStatus.CANCELLED);

        if (actor.getRole() == UserRole.FARMER && b.getStatus() == BookingStatus.CONFIRMED
                && Duration.between(LocalDateTime.now(), b.getStartTime()).toHours() < freeCancellationHours) {
            b.setCancellationReason(req.reason().trim() + " (Late cancellation inside " + freeCancellationHours + "h window)");
        } else {
            b.setCancellationReason(req.reason().trim());
        }
        b.setStatus(BookingStatus.CANCELLED);
        b.setCancelledBy(actor);
        bookingRepository.save(b);
        releaseBookingSlots(b);

        User otherParty = actor.getId().equals(b.getFarmer().getId()) ? b.getOwner() : b.getFarmer();
        notificationService.notify(otherParty,
                "Booking " + b.getReferenceNumber() + " cancelled",
                actor.getFullName() + " cancelled the booking for " + b.getMachinery().getName() + ". Reason: " + req.reason(),
                "BOOKING_CANCELLED", "BOOKING", b.getId());
        auditLogService.record(actor, "BOOKING_CANCEL", "BOOKING", b.getId(), req.reason());
        return toDto(b);
    }

    @Scheduled(fixedDelay = 300_000L)
    @Transactional
    public void expireStalePendingBookings() {
        List<Booking> stale = bookingRepository.findByStatusAndExpiresAtBefore(BookingStatus.PENDING, LocalDateTime.now());
        for (Booking b : stale) {
            b.setStatus(BookingStatus.EXPIRED);
            bookingRepository.save(b);
            releaseBookingSlots(b);
            notificationService.notify(b.getFarmer(),
                    "Booking " + b.getReferenceNumber() + " expired",
                    "The owner did not respond before the confirmation window closed. Your slot has been released.",
                    "BOOKING_EXPIRED", "BOOKING", b.getId());
        }
    }

    public static void validateTransition(BookingStatus from, BookingStatus to) {
        Set<BookingStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(from, Set.of());
        if (!allowed.contains(to)) {
            throw new BadRequestException("Invalid booking status transition from " + from + " to " + to + ".");
        }
    }

    private void releaseBookingSlots(Booking b) {
        List<AvailabilitySlot> slots = slotRepository.findByBookingId(b.getId());
        slotRepository.deleteAll(slots);
    }

    private void ensureAccess(User user, Booking b) {
        if (user.getRole() == UserRole.ADMIN) return;
        if (!b.getFarmer().getId().equals(user.getId()) && !b.getOwner().getId().equals(user.getId())) {
            throw new ForbiddenException("You do not have access to this booking.");
        }
    }

    private BigDecimal computeSavingsAgainstCategoryAverage(Machinery m, CostBreakdownDto chosen) {
        List<Machinery> peers = machineryRepository.findByApprovalStatusAndActiveTrue(ApprovalStatus.APPROVED).stream()
                .filter(p -> p.getCategory().getId().equals(m.getCategory().getId())
                        && p.getPricingType() == m.getPricingType()
                        && !p.getId().equals(m.getId()))
                .toList();
        if (peers.isEmpty()) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal avgUnit = peers.stream().map(Machinery::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(peers.size()), 2, RoundingMode.HALF_UP);
        BigDecimal diff = avgUnit.subtract(chosen.unitPrice()).multiply(chosen.billableUnits());
        return diff.compareTo(BigDecimal.ZERO) > 0 ? diff.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    private String generateReference() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        StringBuilder suffix = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            suffix.append(REF_CHARS.charAt(RANDOM.nextInt(REF_CHARS.length())));
        }
        return "AGS-" + datePart + "-" + suffix;
    }

    public BookingDto toDto(Booking b) {
        PaymentDto pDto = paymentRepository.findByBookingId(b.getId())
                .map(p -> new PaymentDto(p.getId(), b.getId(), p.getTransactionReference(),
                        p.getMethod(), p.getAmount(), p.getStatus(), p.isSimulated(), p.getPaidAt(), p.getNotes()))
                .orElse(null);
        boolean hasReview = reviewRepository.existsByBookingId(b.getId());
        return new BookingDto(
                b.getId(), b.getReferenceNumber(),
                b.getFarmer().getId(), b.getFarmer().getFullName(),
                b.getOwner().getId(), b.getOwner().getFullName(),
                b.getMachinery().getId(), b.getMachinery().getName(), b.getMachinery().getCategory().getName(),
                b.getActivity() != null ? b.getActivity().getId() : null,
                b.getActivity() != null ? b.getActivity().getName() : null,
                b.getStartTime(), b.getEndTime(), b.getDurationHours(), b.getDurationDays(), b.getLandSizeAcres(),
                b.getPricingTypeSnapshot(), b.getUnitPriceSnapshot(), b.getTransportRatePerKmSnapshot(),
                b.getTransportBillingModeSnapshot(), b.isOperatorIncludedSnapshot(), b.isFuelIncludedSnapshot(),
                b.getDistanceKm(), b.getBillableDistanceKm(), b.isDistanceIsApproximate(), b.getRoutingProvider(),
                b.getBaseCost(), b.getTransportCost(), b.getAdditionalCharges(), b.getTotalCost(),
                b.getEstimatedMarketSavings(),
                b.getFarmLatitude(), b.getFarmLongitude(), b.getFarmAddress(),
                b.getPaymentMethod(), b.getStatus(),
                b.getFarmerNotes(), b.getOwnerNotes(), b.getCancellationReason(),
                pDto, hasReview, b.getCreatedAt(), b.getUpdatedAt()
        );
    }
}
