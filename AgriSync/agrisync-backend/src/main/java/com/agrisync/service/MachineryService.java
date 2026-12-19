package com.agrisync.service;

import com.agrisync.dto.Dto.*;
import com.agrisync.entity.*;
import com.agrisync.exception.BadRequestException;
import com.agrisync.exception.ForbiddenException;
import com.agrisync.exception.ResourceNotFoundException;
import com.agrisync.optimization.RecommendationService;
import com.agrisync.repository.*;
import com.agrisync.util.HaversineUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class MachineryService {
    private final MachineryRepository machineryRepository;
    private final MachineryCategoryRepository categoryRepository;
    private final CategoryActivityMappingRepository mappingRepository;
    private final DistrictRepository districtRepository;
    private final MandalRepository mandalRepository;
    private final VillageRepository villageRepository;
    private final OwnerProfileRepository ownerProfileRepository;
    private final AvailabilitySlotRepository slotRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public MachineryService(
            MachineryRepository machineryRepository,
            MachineryCategoryRepository categoryRepository,
            CategoryActivityMappingRepository mappingRepository,
            DistrictRepository districtRepository,
            MandalRepository mandalRepository,
            VillageRepository villageRepository,
            OwnerProfileRepository ownerProfileRepository,
            AvailabilitySlotRepository slotRepository,
            NotificationService notificationService,
            AuditLogService auditLogService) {
        this.machineryRepository = machineryRepository;
        this.categoryRepository = categoryRepository;
        this.mappingRepository = mappingRepository;
        this.districtRepository = districtRepository;
        this.mandalRepository = mandalRepository;
        this.villageRepository = villageRepository;
        this.ownerProfileRepository = ownerProfileRepository;
        this.slotRepository = slotRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<MachineryDto> searchPublic(Long categoryId, Long activityId, Long districtId, Boolean operatorIncluded, String q) {
        Set<Long> allowedCategories = activityId == null
                ? Set.of()
                : mappingRepository.findByActivityId(activityId).stream()
                        .map(cam -> cam.getCategory().getId())
                        .collect(Collectors.toSet());

        return machineryRepository.findByApprovalStatusAndActiveTrue(ApprovalStatus.APPROVED).stream()
                .filter(m -> categoryId == null || m.getCategory().getId().equals(categoryId))
                .filter(m -> activityId == null || allowedCategories.contains(m.getCategory().getId()))
                .filter(m -> districtId == null || m.getDistrict().getId().equals(districtId))
                .filter(m -> operatorIncluded == null || m.isOperatorIncluded() == operatorIncluded)
                .filter(m -> q == null || q.isBlank()
                        || m.getName().toLowerCase().contains(q.toLowerCase())
                        || m.getShortDescription().toLowerCase().contains(q.toLowerCase())
                        || m.getVillage().getName().toLowerCase().contains(q.toLowerCase())
                        || m.getMandal().getName().toLowerCase().contains(q.toLowerCase()))
                .map(m -> enrichDto(m, null))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MachineryDto> findNearby(double lat, double lng, double radiusKm, Long categoryId) {
        if (radiusKm <= 0 || radiusKm > 100) {
            throw new BadRequestException("Search radius must be between 1 and 100 km.");
        }
        return machineryRepository.findByApprovalStatusAndActiveTrueAndAvailabilityStatus(
                        ApprovalStatus.APPROVED, AvailabilityStatus.AVAILABLE).stream()
                .filter(m -> categoryId == null || m.getCategory().getId().equals(categoryId))
                .map(m -> new Object[]{m, HaversineUtil.distanceKm(lat, lng, m.getLatitude().doubleValue(), m.getLongitude().doubleValue())})
                .filter(pair -> (double) pair[1] <= radiusKm)
                .sorted(Comparator.comparingDouble(pair -> (double) pair[1]))
                .map(pair -> enrichDto((Machinery) pair[0], Math.round(((double) pair[1]) * 100.0) / 100.0))
                .toList();
    }

    @Transactional(readOnly = true)
    public MachineryDto getById(Long id) {
        Machinery m = machineryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Machinery listing not found."));
        return enrichDto(m, null);
    }

    @Transactional(readOnly = true)
    public List<MachineryDto> getByOwner(Long ownerId) {
        return machineryRepository.findByOwnerIdOrderByCreatedAtDesc(ownerId).stream()
                .map(m -> enrichDto(m, null))
                .toList();
    }

    @Transactional
    public MachineryDto create(User owner, MachineryUpsertRequest req) {
        Machinery m = new Machinery();
        m.setOwner(owner);
        applyFields(m, req);
        m.setApprovalStatus(ApprovalStatus.PENDING);
        m.setActive(true);
        m = machineryRepository.save(m);
        auditLogService.record(owner, "MACHINERY_CREATE", "MACHINERY", m.getId(), m.getName());
        return enrichDto(m, null);
    }

    @Transactional
    public MachineryDto update(User actor, Long id, MachineryUpsertRequest req) {
        Machinery m = machineryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Machinery listing not found."));
        ensureOwnerOrAdmin(actor, m);
        applyFields(m, req);
        if (actor.getRole() == UserRole.OWNER) {
            m.setApprovalStatus(ApprovalStatus.PENDING);
        }
        m = machineryRepository.save(m);
        auditLogService.record(actor, "MACHINERY_UPDATE", "MACHINERY", m.getId(), m.getName());
        return enrichDto(m, null);
    }

    @Transactional
    public void deactivate(User actor, Long id) {
        Machinery m = machineryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Machinery listing not found."));
        ensureOwnerOrAdmin(actor, m);
        m.setActive(false);
        m.setAvailabilityStatus(AvailabilityStatus.UNAVAILABLE);
        machineryRepository.save(m);
        auditLogService.record(actor, "MACHINERY_DEACTIVATE", "MACHINERY", m.getId(), m.getName());
    }

    @Transactional
    public MachineryDto decideApproval(User admin, Long id, ApprovalDecisionRequest req) {
        Machinery m = machineryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Machinery listing not found."));
        m.setApprovalStatus(req.status());
        m.setApprovalNotes(req.notes());
        m.setApprovedAt(Instant.now());
        m.setApprovedBy(admin);
        machineryRepository.save(m);

        notificationService.notify(m.getOwner(),
                "Listing " + req.status().name(),
                "Your machinery listing \"" + m.getName() + "\" has been marked " + req.status().name()
                        + (req.notes() != null && !req.notes().isBlank() ? ": " + req.notes() : "."),
                "LISTING_" + req.status().name(), "MACHINERY", m.getId());
        auditLogService.record(admin, "MACHINERY_" + req.status().name(), "MACHINERY", m.getId(), req.notes());
        return enrichDto(m, null);
    }

    @Transactional(readOnly = true)
    public List<AvailabilitySlotDto> getAvailability(Long machineryId) {
        if (!machineryRepository.existsById(machineryId)) {
            throw new ResourceNotFoundException("Machinery listing not found.");
        }
        return slotRepository.findByMachineryIdAndEndTimeAfterOrderByStartTimeAsc(machineryId, LocalDateTime.now().minusDays(1))
                .stream()
                .map(s -> new AvailabilitySlotDto(s.getId(), machineryId, s.getStartTime(), s.getEndTime(),
                        s.getSlotType(), s.getReason(), s.getBooking() != null ? s.getBooking().getId() : null))
                .toList();
    }

    @Transactional
    public AvailabilitySlotDto addBlock(User actor, Long machineryId, AvailabilitySlotRequest req) {
        Machinery m = machineryRepository.findById(machineryId)
                .orElseThrow(() -> new ResourceNotFoundException("Machinery listing not found."));
        ensureOwnerOrAdmin(actor, m);
        if (!req.endTime().isAfter(req.startTime())) {
            throw new BadRequestException("Block end time must be after start time.");
        }
        AvailabilitySlot slot = new AvailabilitySlot();
        slot.setMachinery(m);
        slot.setStartTime(req.startTime());
        slot.setEndTime(req.endTime());
        slot.setSlotType(req.slotType());
        slot.setReason(req.reason());
        slot = slotRepository.save(slot);
        return new AvailabilitySlotDto(slot.getId(), machineryId, slot.getStartTime(), slot.getEndTime(),
                slot.getSlotType(), slot.getReason(), null);
    }

    private void applyFields(Machinery m, MachineryUpsertRequest req) {
        MachineryCategory cat = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));
        District d = districtRepository.findById(req.districtId())
                .orElseThrow(() -> new ResourceNotFoundException("District not found."));
        Mandal md = mandalRepository.findById(req.mandalId())
                .orElseThrow(() -> new ResourceNotFoundException("Mandal not found."));
        Village v = villageRepository.findById(req.villageId())
                .orElseThrow(() -> new ResourceNotFoundException("Village not found."));
        if (!md.getDistrict().getId().equals(d.getId()) || !v.getMandal().getId().equals(md.getId())) {
            throw new BadRequestException("Selected village and mandal do not belong to the chosen district.");
        }
        m.setCategory(cat);
        m.setName(req.name().trim());
        m.setShortDescription(req.shortDescription().trim());
        m.setImageUrl(req.imageUrl());
        m.setPrice(req.price());
        m.setPricingType(req.pricingType());
        m.setTransportChargePerKm(req.transportChargePerKm());
        m.setOperatorIncluded(req.operatorIncluded());
        m.setFuelIncluded(req.fuelIncluded());
        m.setDistrict(d);
        m.setMandal(md);
        m.setVillage(v);
        m.setLatitude(req.latitude());
        m.setLongitude(req.longitude());
        m.setAvailabilityStatus(req.availabilityStatus());
    }

    private void ensureOwnerOrAdmin(User actor, Machinery m) {
        if (actor.getRole() != UserRole.ADMIN && !m.getOwner().getId().equals(actor.getId())) {
            throw new ForbiddenException("You can only modify your own machinery listings.");
        }
    }

    private MachineryDto enrichDto(Machinery m, Double distanceKm) {
        VerificationStatus ownerStatus = ownerProfileRepository.findByUserId(m.getOwner().getId())
                .map(OwnerProfile::getVerificationStatus)
                .orElse(VerificationStatus.PENDING);
        MachineryDto base = RecommendationService.toMachineryDto(m, distanceKm, null);
        return new MachineryDto(
                base.id(), base.ownerId(), base.ownerName(), ownerStatus,
                base.categoryId(), base.categoryName(), base.name(), base.shortDescription(), base.imageUrl(),
                base.price(), base.pricingType(), base.transportChargePerKm(),
                base.operatorIncluded(), base.fuelIncluded(),
                base.districtId(), base.districtName(), base.mandalId(), base.mandalName(),
                base.villageId(), base.villageName(), base.latitude(), base.longitude(),
                base.availabilityStatus(), base.approvalStatus(), base.approvalNotes(),
                base.active(), base.averageRating(), base.reviewCount(),
                distanceKm, null, base.createdAt()
        );
    }
}
