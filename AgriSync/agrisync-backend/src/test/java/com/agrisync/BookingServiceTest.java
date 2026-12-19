package com.agrisync;

import com.agrisync.entity.BookingStatus;
import com.agrisync.exception.BadRequestException;
import com.agrisync.service.BookingService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BookingServiceTest {
    @Test
    void allowsValidLifecycleTransitions() {
        assertDoesNotThrow(() -> BookingService.validateTransition(BookingStatus.PENDING, BookingStatus.CONFIRMED));
        assertDoesNotThrow(() -> BookingService.validateTransition(BookingStatus.CONFIRMED, BookingStatus.DISPATCHED));
        assertDoesNotThrow(() -> BookingService.validateTransition(BookingStatus.DISPATCHED, BookingStatus.IN_PROGRESS));
        assertDoesNotThrow(() -> BookingService.validateTransition(BookingStatus.IN_PROGRESS, BookingStatus.COMPLETED));
        assertDoesNotThrow(() -> BookingService.validateTransition(BookingStatus.PENDING, BookingStatus.REJECTED));
        assertDoesNotThrow(() -> BookingService.validateTransition(BookingStatus.CONFIRMED, BookingStatus.CANCELLED));
    }

    @Test
    void rejectsInvalidTransitions() {
        assertThrows(BadRequestException.class, () -> BookingService.validateTransition(BookingStatus.COMPLETED, BookingStatus.CANCELLED));
        assertThrows(BadRequestException.class, () -> BookingService.validateTransition(BookingStatus.REJECTED, BookingStatus.CONFIRMED));
        assertThrows(BadRequestException.class, () -> BookingService.validateTransition(BookingStatus.PENDING, BookingStatus.COMPLETED));
        assertThrows(BadRequestException.class, () -> BookingService.validateTransition(BookingStatus.IN_PROGRESS, BookingStatus.CANCELLED));
    }
}
