package com.agrisync.controller;

import com.agrisync.dto.Dto.*;
import com.agrisync.security.CurrentUserProvider;
import com.agrisync.service.BookingService;
import com.agrisync.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
public class BookingController {
    private final BookingService bookingService;
    private final PaymentService paymentService;
    private final CurrentUserProvider currentUserProvider;

    public BookingController(BookingService bookingService, PaymentService paymentService, CurrentUserProvider currentUserProvider) {
        this.bookingService = bookingService;
        this.paymentService = paymentService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping("/bookings")
    public ResponseEntity<BookingDto> create(
            @Valid @RequestBody CreateBookingRequest req,
            @RequestHeader(value = "X-Idempotency-Key", required = false) String idempotencyKey) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookingService.createBooking(currentUserProvider.getCurrentUser(), req, idempotencyKey));
    }

    @GetMapping("/bookings")
    public ResponseEntity<List<BookingDto>> list() {
        return ResponseEntity.ok(bookingService.listForUser(currentUserProvider.getCurrentUser()));
    }

    @GetMapping("/bookings/{id}")
    public ResponseEntity<BookingDto> get(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.getById(currentUserProvider.getCurrentUser(), id));
    }

    @PatchMapping("/bookings/{id}/status")
    public ResponseEntity<BookingDto> updateStatus(@PathVariable Long id, @Valid @RequestBody BookingStatusUpdateRequest req) {
        return ResponseEntity.ok(bookingService.updateStatus(currentUserProvider.getCurrentUser(), id, req));
    }

    @PostMapping("/bookings/{id}/cancel")
    public ResponseEntity<BookingDto> cancel(@PathVariable Long id, @Valid @RequestBody CancelBookingRequest req) {
        return ResponseEntity.ok(bookingService.cancelBooking(currentUserProvider.getCurrentUser(), id, req));
    }

    @PostMapping("/payments/simulate")
    public ResponseEntity<PaymentDto> simulatePayment(@Valid @RequestBody SimulatePaymentRequest req) {
        return ResponseEntity.ok(paymentService.processSimulatedPayment(currentUserProvider.getCurrentUser(), req));
    }
}
