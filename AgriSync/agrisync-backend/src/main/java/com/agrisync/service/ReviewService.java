package com.agrisync.service;

import com.agrisync.dto.Dto.CreateReviewRequest;
import com.agrisync.dto.Dto.ReviewDto;
import com.agrisync.entity.*;
import com.agrisync.exception.BadRequestException;
import com.agrisync.exception.ConflictException;
import com.agrisync.exception.ForbiddenException;
import com.agrisync.exception.ResourceNotFoundException;
import com.agrisync.repository.BookingRepository;
import com.agrisync.repository.MachineryRepository;
import com.agrisync.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class ReviewService {
    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final MachineryRepository machineryRepository;
    private final NotificationService notificationService;

    public ReviewService(ReviewRepository reviewRepository, BookingRepository bookingRepository,
                         MachineryRepository machineryRepository, NotificationService notificationService) {
        this.reviewRepository = reviewRepository;
        this.bookingRepository = bookingRepository;
        this.machineryRepository = machineryRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public ReviewDto createReview(User farmer, CreateReviewRequest req) {
        Booking booking = bookingRepository.findById(req.bookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
        if (!booking.getFarmer().getId().equals(farmer.getId())) {
            throw new ForbiddenException("Only the renting farmer can review this booking.");
        }
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new BadRequestException("You can only review a completed booking.");
        }
        if (reviewRepository.existsByBookingId(booking.getId())) {
            throw new ConflictException("A review has already been submitted for this booking.");
        }

        Review r = new Review();
        r.setBooking(booking);
        r.setMachinery(booking.getMachinery());
        r.setFarmer(farmer);
        r.setRating(req.rating());
        r.setComment(req.comment() != null ? req.comment().trim() : null);
        r = reviewRepository.save(r);

        Machinery m = booking.getMachinery();
        BigDecimal avg = reviewRepository.calculateAverageRating(m.getId());
        long count = reviewRepository.countByMachineryId(m.getId());
        m.setAverageRating(avg != null ? avg.setScale(2, RoundingMode.HALF_UP) : null);
        m.setReviewCount((int) count);
        machineryRepository.save(m);

        notificationService.notify(m.getOwner(),
                "New review received",
                farmer.getFullName() + " rated " + m.getName() + " " + req.rating() + "/5.",
                "REVIEW_CREATED", "MACHINERY", m.getId());
        return toDto(r);
    }

    @Transactional(readOnly = true)
    public List<ReviewDto> forMachinery(Long machineryId) {
        return reviewRepository.findByMachineryIdOrderByCreatedAtDesc(machineryId).stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<ReviewDto> forOwner(Long ownerId) {
        return reviewRepository.findByMachineryOwnerIdOrderByCreatedAtDesc(ownerId).stream().map(this::toDto).toList();
    }

    private ReviewDto toDto(Review r) {
        return new ReviewDto(r.getId(), r.getBooking().getId(), r.getMachinery().getId(),
                r.getMachinery().getName(), r.getFarmer().getId(), r.getFarmer().getFullName(),
                r.getRating(), r.getComment(), r.getCreatedAt());
    }
}
