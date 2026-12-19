package com.agrisync.controller;

import com.agrisync.dto.Dto.*;
import com.agrisync.entity.*;
import com.agrisync.exception.ResourceNotFoundException;
import com.agrisync.repository.*;
import com.agrisync.security.CurrentUserProvider;
import com.agrisync.service.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final UserRepository userRepository;
    private final OwnerProfileRepository ownerProfileRepository;
    private final MachineryRepository machineryRepository;
    private final MachineryCategoryRepository categoryRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuthService authService;
    private final MachineryService machineryService;
    private final LocationService locationService;
    private final ComplaintService complaintService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final CurrentUserProvider currentUserProvider;

    public AdminController(UserRepository userRepository, OwnerProfileRepository ownerProfileRepository,
                           MachineryRepository machineryRepository, MachineryCategoryRepository categoryRepository,
                           AuditLogRepository auditLogRepository, AuthService authService,
                           MachineryService machineryService, LocationService locationService,
                           ComplaintService complaintService, NotificationService notificationService,
                           AuditLogService auditLogService, CurrentUserProvider currentUserProvider) {
        this.userRepository = userRepository;
        this.ownerProfileRepository = ownerProfileRepository;
        this.machineryRepository = machineryRepository;
        this.categoryRepository = categoryRepository;
        this.auditLogRepository = auditLogRepository;
        this.authService = authService;
        this.machineryService = machineryService;
        this.locationService = locationService;
        this.complaintService = complaintService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserSummary>> users(@RequestParam(required = false) UserRole role) {
        List<User> list = role == null ? userRepository.findAll() : userRepository.findByRoleOrderByCreatedAtDesc(role);
        return ResponseEntity.ok(list.stream().map(authService::toUserSummary).toList());
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<UserSummary> setAccountStatus(@PathVariable Long id, @RequestBody AccountStatusRequest req) {
        User admin = currentUserProvider.getCurrentUser();
        User target = userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found."));
        target.setActive(req.active());
        target.setSuspendedReason(req.active() ? null : req.reason());
        userRepository.save(target);
        auditLogService.record(admin, req.active() ? "USER_ACTIVATE" : "USER_SUSPEND", "USER", target.getId(), req.reason());
        return ResponseEntity.ok(authService.toUserSummary(target));
    }

    @PatchMapping("/owners/{userId}/verify")
    public ResponseEntity<UserSummary> verifyOwner(@PathVariable Long userId, @Valid @RequestBody OwnerVerificationRequest req) {
        User admin = currentUserProvider.getCurrentUser();
        OwnerProfile profile = ownerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Owner profile not found."));
        profile.setVerificationStatus(req.status());
        profile.setVerificationNotes(req.notes());
        profile.setVerifiedBy(admin);
        profile.setVerifiedAt(Instant.now());
        ownerProfileRepository.save(profile);
        notificationService.notify(profile.getUser(), "Owner Verification " + req.status().name(),
                "Your owner verification status is now " + req.status().name() + ".", "OWNER_VERIFICATION", "USER", userId);
        auditLogService.record(admin, "OWNER_" + req.status().name(), "USER", userId, req.notes());
        return ResponseEntity.ok(authService.toUserSummary(profile.getUser()));
    }

    @GetMapping("/machinery/pending")
    public ResponseEntity<List<MachineryDto>> pendingMachinery() {
        List<Long> ids = machineryRepository.findByApprovalStatusOrderByCreatedAtDesc(ApprovalStatus.PENDING)
                .stream().map(Machinery::getId).toList();
        return ResponseEntity.ok(ids.stream().map(machineryService::getById).toList());
    }

    @PatchMapping("/machinery/{id}/approval")
    public ResponseEntity<MachineryDto> approveMachinery(@PathVariable Long id, @Valid @RequestBody ApprovalDecisionRequest req) {
        return ResponseEntity.ok(machineryService.decideApproval(currentUserProvider.getCurrentUser(), id, req));
    }

    @PostMapping("/categories")
    public ResponseEntity<CategoryDto> createCategory(@Valid @RequestBody CategoryUpsertRequest req) {
        MachineryCategory c = new MachineryCategory();
        c.setName(req.name().trim());
        c.setSlug(req.slug().trim().toLowerCase());
        c.setDescription(req.description());
        c.setDefaultHoursPerAcre(req.defaultHoursPerAcre());
        c.setActive(req.active());
        c = categoryRepository.save(c);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CategoryDto(c.getId(), c.getName(), c.getSlug(), c.getDescription(), c.getDefaultHoursPerAcre(), c.isActive()));
    }

    @PutMapping("/categories/{id}")
    public ResponseEntity<CategoryDto> updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryUpsertRequest req) {
        MachineryCategory c = categoryRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category not found."));
        c.setName(req.name().trim());
        c.setSlug(req.slug().trim().toLowerCase());
        c.setDescription(req.description());
        c.setDefaultHoursPerAcre(req.defaultHoursPerAcre());
        c.setActive(req.active());
        c = categoryRepository.save(c);
        return ResponseEntity.ok(new CategoryDto(c.getId(), c.getName(), c.getSlug(), c.getDescription(), c.getDefaultHoursPerAcre(), c.isActive()));
    }

    @PostMapping("/locations/import")
    public ResponseEntity<Map<String, Integer>> importLocations(@RequestParam("file") MultipartFile file) {
        Map<String, Integer> result = locationService.importCsvDataset(file);
        auditLogService.record(currentUserProvider.getCurrentUser(), "LOCATION_IMPORT", "LOCATION", null, result.toString());
        return ResponseEntity.ok(result);
    }

    @PatchMapping("/complaints/{id}/resolve")
    public ResponseEntity<ComplaintDto> resolveComplaint(@PathVariable Long id, @Valid @RequestBody ResolveComplaintRequest req) {
        return ResponseEntity.ok(complaintService.resolve(currentUserProvider.getCurrentUser(), id, req));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<List<AuditLog>> auditLogs() {
        return ResponseEntity.ok(auditLogRepository.findTop100ByOrderByCreatedAtDesc());
    }
}
