package com.agrisync.controller;

import com.agrisync.dto.Dto.*;
import com.agrisync.entity.User;
import com.agrisync.security.CurrentUserProvider;
import com.agrisync.service.ComplaintService;
import com.agrisync.service.NotificationService;
import com.agrisync.service.ReviewService;
import com.agrisync.util.FileUploadService;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class EngagementController {
    private final ReviewService reviewService;
    private final NotificationService notificationService;
    private final ComplaintService complaintService;
    private final FileUploadService fileUploadService;
    private final CurrentUserProvider currentUserProvider;

    public EngagementController(ReviewService reviewService, NotificationService notificationService,
                                ComplaintService complaintService, FileUploadService fileUploadService,
                                CurrentUserProvider currentUserProvider) {
        this.reviewService = reviewService;
        this.notificationService = notificationService;
        this.complaintService = complaintService;
        this.fileUploadService = fileUploadService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping("/reviews")
    @PreAuthorize("hasRole('FARMER')")
    public ResponseEntity<ReviewDto> createReview(@Valid @RequestBody CreateReviewRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.createReview(currentUserProvider.getCurrentUser(), req));
    }

    @GetMapping("/owner/reviews")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<List<ReviewDto>> ownerReviews() {
        return ResponseEntity.ok(reviewService.forOwner(currentUserProvider.getCurrentUser().getId()));
    }

    @GetMapping("/notifications")
    public ResponseEntity<Map<String, Object>> notifications() {
        User u = currentUserProvider.getCurrentUser();
        return ResponseEntity.ok(Map.of(
                "unreadCount", notificationService.unreadCount(u.getId()),
                "items", notificationService.listForUser(u.getId())
        ));
    }

    @PatchMapping("/notifications/{id}/read")
    public ResponseEntity<NotificationDto> markRead(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.markRead(id, currentUserProvider.getCurrentUser().getId()));
    }

    @PostMapping("/notifications/read-all")
    public ResponseEntity<Void> markAllRead() {
        notificationService.markAllRead(currentUserProvider.getCurrentUser().getId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/complaints")
    public ResponseEntity<ComplaintDto> createComplaint(@Valid @RequestBody CreateComplaintRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(complaintService.create(currentUserProvider.getCurrentUser(), req));
    }

    @GetMapping("/complaints")
    public ResponseEntity<List<ComplaintDto>> listComplaints() {
        return ResponseEntity.ok(complaintService.listForUser(currentUserProvider.getCurrentUser()));
    }

    @GetMapping("/uploads/{filename}")
    public ResponseEntity<Resource> serveUpload(@PathVariable String filename) {
        Path file = fileUploadService.resolveSafe(filename);
        if (!Files.exists(file)) {
            return ResponseEntity.notFound().build();
        }
        MediaType type = filename.endsWith(".png") ? MediaType.IMAGE_PNG
                : (filename.endsWith(".webp") ? MediaType.parseMediaType("image/webp") : MediaType.IMAGE_JPEG);
        return ResponseEntity.ok().contentType(type).body(new FileSystemResource(file));
    }
}
