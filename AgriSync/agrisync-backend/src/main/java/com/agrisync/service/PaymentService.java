package com.agrisync.service;

import com.agrisync.dto.Dto.PaymentDto;
import com.agrisync.dto.Dto.SimulatePaymentRequest;
import com.agrisync.entity.*;
import com.agrisync.exception.ForbiddenException;
import com.agrisync.exception.ResourceNotFoundException;
import com.agrisync.repository.BookingRepository;
import com.agrisync.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.UUID;

/**
 * Handles Cash on Service and clearly-labeled Simulated UPI payments only.
 * No real banking credentials or payment gateways are integrated.
 */
@Service
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final NotificationService notificationService;

    public PaymentService(PaymentRepository paymentRepository, BookingRepository bookingRepository, NotificationService notificationService) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public PaymentDto processSimulatedPayment(User actor, SimulatePaymentRequest req) {
        Booking booking = bookingRepository.findById(req.bookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
        if (actor.getRole() != UserRole.ADMIN && !booking.getFarmer().getId().equals(actor.getId())) {
            throw new ForbiddenException("Only the renting farmer or an admin can submit payment for this booking.");
        }
        Payment payment = paymentRepository.findByBookingId(booking.getId())
                .orElseGet(() -> {
                    Payment created = new Payment();
                    created.setBooking(booking);
                    created.setAmount(booking.getTotalCost());
                    created.setTransactionReference("SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
                    return created;
                });

        payment.setMethod(req.method());
        payment.setSimulated(true);

        if (req.simulateFailure()) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setNotes("Simulated payment failure (demo environment — no real charge).");
        } else if (req.method() == PaymentMethod.SIMULATED_UPI) {
            payment.setStatus(PaymentStatus.COMPLETED);
            payment.setPaidAt(Instant.now());
            payment.setTransactionReference("SIM-UPI-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            payment.setNotes("Simulated UPI payment completed (no real money transferred).");
        } else {
            payment.setStatus(PaymentStatus.PENDING);
            payment.setNotes("Cash on service selected — to be settled upon rental completion.");
        }
        payment = paymentRepository.save(payment);

        notificationService.notify(booking.getOwner(),
                "Payment update for " + booking.getReferenceNumber(),
                "Payment status is now " + payment.getStatus().name() + " (" + payment.getMethod().name() + ", simulated).",
                "PAYMENT_" + payment.getStatus().name(), "BOOKING", booking.getId());
        return new PaymentDto(payment.getId(), booking.getId(), payment.getTransactionReference(),
                payment.getMethod(), payment.getAmount(), payment.getStatus(), payment.isSimulated(),
                payment.getPaidAt(), payment.getNotes());
    }
}
