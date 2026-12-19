package com.agrisync.service;

import com.agrisync.dto.Dto.*;
import com.agrisync.entity.*;
import com.agrisync.exception.ResourceNotFoundException;
import com.agrisync.repository.BookingRepository;
import com.agrisync.repository.ComplaintRepository;
import com.agrisync.repository.MachineryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;

@Service
public class ComplaintService {
    private final ComplaintRepository complaintRepository;
    private final BookingRepository bookingRepository;
    private final MachineryRepository machineryRepository;
    private final NotificationService notificationService;

    public ComplaintService(ComplaintRepository complaintRepository, BookingRepository bookingRepository,
                            MachineryRepository machineryRepository, NotificationService notificationService) {
        this.complaintRepository = complaintRepository;
        this.bookingRepository = bookingRepository;
        this.machineryRepository = machineryRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public ComplaintDto create(User reporter, CreateComplaintRequest req) {
        Complaint c = new Complaint();
        c.setReporter(reporter);
        if (req.bookingId() != null) {
            c.setBooking(bookingRepository.findById(req.bookingId()).orElse(null));
        }
        if (req.machineryId() != null) {
            c.setMachinery(machineryRepository.findById(req.machineryId()).orElse(null));
        }
        c.setSubject(req.subject().trim());
        c.setDescription(req.description().trim());
        c.setStatus(ComplaintStatus.OPEN);
        return toDto(complaintRepository.save(c));
    }

    @Transactional(readOnly = true)
    public List<ComplaintDto> listForUser(User user) {
        List<Complaint> rows = user.getRole() == UserRole.ADMIN
                ? complaintRepository.findAllByOrderByCreatedAtDesc()
                : complaintRepository.findByReporterIdOrderByCreatedAtDesc(user.getId());
        return rows.stream().map(this::toDto).toList();
    }

    @Transactional
    public ComplaintDto resolve(User admin, Long id, ResolveComplaintRequest req) {
        Complaint c = complaintRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found."));
        c.setStatus(req.status());
        c.setResolutionNotes(req.resolutionNotes().trim());
        c.setResolvedBy(admin);
        c.setResolvedAt(Instant.now());
        c = complaintRepository.save(c);
        notificationService.notify(c.getReporter(),
                "Complaint updated: " + c.getSubject(),
                "Status is now " + c.getStatus().name() + ": " + c.getResolutionNotes(),
                "COMPLAINT_UPDATED", "COMPLAINT", c.getId());
        return toDto(c);
    }

    private ComplaintDto toDto(Complaint c) {
        return new ComplaintDto(c.getId(), c.getReporter().getId(), c.getReporter().getFullName(),
                c.getBooking() != null ? c.getBooking().getId() : null,
                c.getMachinery() != null ? c.getMachinery().getId() : null,
                c.getSubject(), c.getDescription(), c.getStatus(),
                c.getResolutionNotes(), c.getResolvedAt(), c.getCreatedAt());
    }
}
