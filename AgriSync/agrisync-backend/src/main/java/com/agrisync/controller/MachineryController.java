package com.agrisync.controller;

import com.agrisync.dto.Dto.*;
import com.agrisync.entity.User;
import com.agrisync.security.CurrentUserProvider;
import com.agrisync.service.MachineryService;
import com.agrisync.service.ReviewService;
import com.agrisync.util.FileUploadService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/machinery")
public class MachineryController {
    private final MachineryService machineryService;
    private final ReviewService reviewService;
    private final FileUploadService fileUploadService;
    private final CurrentUserProvider currentUserProvider;

    public MachineryController(MachineryService machineryService, ReviewService reviewService,
                               FileUploadService fileUploadService, CurrentUserProvider currentUserProvider) {
        this.machineryService = machineryService;
        this.reviewService = reviewService;
        this.fileUploadService = fileUploadService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    public ResponseEntity<List<MachineryDto>> search(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long activityId,
            @RequestParam(required = false) Long districtId,
            @RequestParam(required = false) Boolean operatorIncluded,
            @RequestParam(required = false) String q) {
        return ResponseEntity.ok(machineryService.searchPublic(categoryId, activityId, districtId, operatorIncluded, q));
    }

    @GetMapping("/nearby")
    public ResponseEntity<List<MachineryDto>> nearby(
            @RequestParam double lat,
            @RequestParam double lng,
            @RequestParam(defaultValue = "25") double radiusKm,
            @RequestParam(required = false) Long categoryId) {
        return ResponseEntity.ok(machineryService.findNearby(lat, lng, radiusKm, categoryId));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<List<MachineryDto>> myListings() {
        User owner = currentUserProvider.getCurrentUser();
        return ResponseEntity.ok(machineryService.getByOwner(owner.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<MachineryDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(machineryService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    public ResponseEntity<MachineryDto> create(@Valid @RequestBody MachineryUpsertRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(machineryService.create(currentUserProvider.getCurrentUser(), req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    public ResponseEntity<MachineryDto> update(@PathVariable Long id, @Valid @RequestBody MachineryUpsertRequest req) {
        return ResponseEntity.ok(machineryService.update(currentUserProvider.getCurrentUser(), id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        machineryService.deactivate(currentUserProvider.getCurrentUser(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/upload-image")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    public ResponseEntity<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(Map.of("imageUrl", fileUploadService.saveImage(file)));
    }

    @GetMapping("/{id}/availability")
    public ResponseEntity<List<AvailabilitySlotDto>> availability(@PathVariable Long id) {
        return ResponseEntity.ok(machineryService.getAvailability(id));
    }

    @PostMapping("/{id}/availability")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    public ResponseEntity<AvailabilitySlotDto> addAvailabilityBlock(
            @PathVariable Long id, @Valid @RequestBody AvailabilitySlotRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(machineryService.addBlock(currentUserProvider.getCurrentUser(), id, req));
    }

    @GetMapping("/{id}/reviews")
    public ResponseEntity<List<ReviewDto>> reviews(@PathVariable Long id) {
        return ResponseEntity.ok(reviewService.forMachinery(id));
    }
}
