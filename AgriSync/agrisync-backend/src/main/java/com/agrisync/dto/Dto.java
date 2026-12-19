package com.agrisync.dto;

import com.agrisync.entity.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class Dto {
    private Dto() {}

    // --- Auth ---
    public record RegisterRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid 10-digit Indian mobile number") String phone,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotNull UserRole role, // Only FARMER or OWNER allowed; ADMIN rejected server-side
            @Size(max = 5) String preferredLanguage,
            Long districtId,
            Long mandalId,
            Long villageId,
            @Size(max = 300) String address,
            @DecimalMin("0.1") @DecimalMax("500.0") BigDecimal landSizeAcres,
            @Size(max = 160) String businessName,
            @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
            @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude
    ) {}

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record AuthResponse(String token, UserSummary user) {}

    public record UserSummary(
            Long id, String fullName, String email, String phone, UserRole role,
            String preferredLanguage, boolean active, Instant createdAt,
            FarmerProfileDto farmerProfile, OwnerProfileDto ownerProfile
    ) {}

    public record FarmerProfileDto(
            Long districtId, String districtName, Long mandalId, String mandalName,
            Long villageId, String villageName, String farmAddress, BigDecimal landSizeAcres,
            BigDecimal latitude, BigDecimal longitude
    ) {}

    public record OwnerProfileDto(
            String businessName, Long districtId, String districtName, Long mandalId, String mandalName,
            Long villageId, String villageName, String address, BigDecimal latitude, BigDecimal longitude,
            VerificationStatus verificationStatus, String verificationNotes, Instant verifiedAt
    ) {}

    public record ProfileUpdateRequest(
            @NotBlank @Size(max = 120) String fullName,
            @Pattern(regexp = "^[6-9]\\d{9}$") String phone,
            @Pattern(regexp = "^(en|te)$") String preferredLanguage,
            Long districtId, Long mandalId, Long villageId,
            @Size(max = 300) String address,
            @DecimalMin("0.1") @DecimalMax("500.0") BigDecimal landSizeAcres,
            @Size(max = 160) String businessName,
            @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
            @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude
    ) {}

    // --- Locations & Reference ---
    public record DistrictDto(Long id, String stateName, String name, String code, BigDecimal latitude, BigDecimal longitude) {}
    public record MandalDto(Long id, Long districtId, String name, String code, BigDecimal latitude, BigDecimal longitude) {}
    public record VillageDto(Long id, Long mandalId, String name, String pincode, BigDecimal latitude, BigDecimal longitude) {}
    public record CategoryDto(Long id, String name, String slug, String description, BigDecimal defaultHoursPerAcre, boolean active) {}
    public record ActivityDto(Long id, String name, String slug, String description, boolean active, List<CategorySuitabilityDto> categories) {}
    public record CategorySuitabilityDto(Long categoryId, String categoryName, BigDecimal suitabilityScore, boolean primary) {}

    public record CategoryUpsertRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 100) String slug,
            @Size(max = 400) String description,
            @NotNull @DecimalMin("0.1") @DecimalMax("24.0") BigDecimal defaultHoursPerAcre,
            boolean active
    ) {}

    // --- Machinery (Strictly NO horsepower or mechanical specs) ---
    public record MachineryUpsertRequest(
            @NotBlank @Size(max = 160) String name,
            @NotNull Long categoryId,
            @NotBlank @Size(max = 500) String shortDescription,
            @Size(max = 500) String imageUrl,
            @NotNull @DecimalMin("1.00") BigDecimal price,
            @NotNull PricingType pricingType,
            @NotNull @DecimalMin("0.00") BigDecimal transportChargePerKm,
            boolean operatorIncluded,
            boolean fuelIncluded,
            @NotNull Long districtId,
            @NotNull Long mandalId,
            @NotNull Long villageId,
            @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
            @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude,
            @NotNull AvailabilityStatus availabilityStatus
    ) {}

    public record MachineryDto(
            Long id, Long ownerId, String ownerName, VerificationStatus ownerVerificationStatus,
            Long categoryId, String categoryName, String name, String shortDescription, String imageUrl,
            BigDecimal price, PricingType pricingType, BigDecimal transportChargePerKm,
            boolean operatorIncluded, boolean fuelIncluded,
            Long districtId, String districtName, Long mandalId, String mandalName, Long villageId, String villageName,
            BigDecimal latitude, BigDecimal longitude,
            AvailabilityStatus availabilityStatus, ApprovalStatus approvalStatus, String approvalNotes,
            boolean active, BigDecimal averageRating, int reviewCount,
            Double distanceKm, BigDecimal estimatedTotalCost, Instant createdAt
    ) {}

    public record AvailabilitySlotRequest(
            @NotNull LocalDateTime startTime,
            @NotNull LocalDateTime endTime,
            @NotNull SlotType slotType,
            @Size(max = 255) String reason
    ) {}

    public record AvailabilitySlotDto(
            Long id, Long machineryId, LocalDateTime startTime, LocalDateTime endTime,
            SlotType slotType, String reason, Long bookingId
    ) {}

    // --- Routing, Pricing & Recommendation ---
    public record RouteEstimateRequest(
            @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal fromLat,
            @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal fromLng,
            @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal toLat,
            @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal toLng
    ) {}

    public record RouteEstimateResponse(
            BigDecimal distanceKm, BigDecimal durationMinutes, boolean approximate,
            String provider, String disclaimer, List<double[]> polylineCoordinates
    ) {}

    public record PricingEstimateRequest(
            @NotNull Long machineryId,
            @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal farmLatitude,
            @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal farmLongitude,
            @DecimalMin("0.5") BigDecimal durationHours,
            @DecimalMin("0.5") BigDecimal durationDays,
            @DecimalMin("0.1") BigDecimal landSizeAcres,
            @DecimalMin("0.00") BigDecimal additionalCharges
    ) {}

    public record CostBreakdownDto(
            Long machineryId, String machineryName, PricingType pricingType, BigDecimal unitPrice,
            BigDecimal billableUnits, String unitLabel, BigDecimal baseCost,
            BigDecimal roadDistanceKm, BigDecimal billableDistanceKm,
            String transportBillingMode, BigDecimal transportChargePerKm, BigDecimal transportCost,
            BigDecimal additionalCharges, BigDecimal totalCost,
            boolean operatorIncluded, String operatorArrangement,
            boolean fuelIncluded, String fuelArrangement,
            boolean distanceIsApproximate, String routingProvider,
            String routeDisclaimer, BigDecimal routeDurationMinutes
    ) {}

    public record RecommendationRequest(
            Long categoryId, Long activityId,
            @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal farmLatitude,
            @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal farmLongitude,
            @NotNull LocalDateTime startTime,
            @NotNull LocalDateTime endTime,
            @DecimalMin("0.1") BigDecimal landSizeAcres,
            @DecimalMin("0.5") BigDecimal durationHours,
            @DecimalMin("0.5") BigDecimal durationDays,
            @NotNull @DecimalMin("1") @DecimalMax("100") Double radiusKm,
            @DecimalMin("0") BigDecimal maxBudget,
            Boolean operatorRequired
    ) {}

    public record RankedMachineryDto(
            MachineryDto machinery, CostBreakdownDto costBreakdown, RouteEstimateResponse route,
            double totalScore, double costScore, double distanceScore, double ratingScore, double suitabilityScore,
            boolean unratedNeutral, List<String> badges, String explanation
    ) {}

    public record RecommendationResponse(
            RankedMachineryDto bestOverall,
            RankedMachineryDto mostAffordable,
            RankedMachineryDto nearestAvailable,
            RankedMachineryDto highestRated,
            List<RankedMachineryDto> results,
            int totalCandidatesEvaluated,
            int excludedByAvailability,
            int excludedByBudgetOrOperator
    ) {}

    // --- Bookings & Payments ---
    public record CreateBookingRequest(
            @NotNull Long machineryId,
            Long activityId,
            @NotNull LocalDateTime startTime,
            @NotNull LocalDateTime endTime,
            @DecimalMin("0.5") BigDecimal durationHours,
            @DecimalMin("0.5") BigDecimal durationDays,
            @DecimalMin("0.1") BigDecimal landSizeAcres,
            @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal farmLatitude,
            @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal farmLongitude,
            @NotBlank @Size(max = 300) String farmAddress,
            @NotNull PaymentMethod paymentMethod,
            @Size(max = 500) String farmerNotes,
            @Size(max = 80) String idempotencyKey
    ) {}

    public record BookingStatusUpdateRequest(
            @NotNull BookingStatus status,
            @Size(max = 500) String notes
    ) {}

    public record CancelBookingRequest(@NotBlank @Size(max = 500) String reason) {}

    public record SimulatePaymentRequest(
            @NotNull Long bookingId,
            @NotNull PaymentMethod method,
            boolean simulateFailure
    ) {}

    public record PaymentDto(
            Long id, Long bookingId, String transactionReference, PaymentMethod method,
            BigDecimal amount, PaymentStatus status, boolean simulated, Instant paidAt, String notes
    ) {}

    public record BookingDto(
            Long id, String referenceNumber, Long farmerId, String farmerName,
            Long ownerId, String ownerName, Long machineryId, String machineryName, String categoryName,
            Long activityId, String activityName,
            LocalDateTime startTime, LocalDateTime endTime,
            BigDecimal durationHours, BigDecimal durationDays, BigDecimal landSizeAcres,
            PricingType pricingTypeSnapshot, BigDecimal unitPriceSnapshot,
            BigDecimal transportRatePerKmSnapshot, String transportBillingModeSnapshot,
            boolean operatorIncludedSnapshot, boolean fuelIncludedSnapshot,
            BigDecimal distanceKm, BigDecimal billableDistanceKm,
            boolean distanceIsApproximate, String routingProvider,
            BigDecimal baseCost, BigDecimal transportCost, BigDecimal additionalCharges, BigDecimal totalCost,
            BigDecimal estimatedMarketSavings,
            BigDecimal farmLatitude, BigDecimal farmLongitude, String farmAddress,
            PaymentMethod paymentMethod, BookingStatus status,
            String farmerNotes, String ownerNotes, String cancellationReason,
            PaymentDto payment, boolean hasReview, Instant createdAt, Instant updatedAt
    ) {}

    // --- Reviews, Notifications, Complaints ---
    public record CreateReviewRequest(
            @NotNull Long bookingId,
            @Min(1) @Max(5) int rating,
            @Size(max = 1000) String comment
    ) {}

    public record ReviewDto(
            Long id, Long bookingId, Long machineryId, String machineryName,
            Long farmerId, String farmerName, int rating, String comment, Instant createdAt
    ) {}

    public record NotificationDto(
            Long id, String title, String message, String eventType,
            String referenceType, Long referenceId, boolean read, Instant createdAt
    ) {}

    public record CreateComplaintRequest(
            Long bookingId, Long machineryId,
            @NotBlank @Size(max = 160) String subject,
            @NotBlank @Size(max = 1500) String description
    ) {}

    public record ResolveComplaintRequest(
            @NotNull ComplaintStatus status,
            @NotBlank @Size(max = 1000) String resolutionNotes
    ) {}

    public record ComplaintDto(
            Long id, Long reporterId, String reporterName, Long bookingId, Long machineryId,
            String subject, String description, ComplaintStatus status,
            String resolutionNotes, Instant resolvedAt, Instant createdAt
    ) {}

    // --- Admin Actions ---
    public record ApprovalDecisionRequest(@NotNull ApprovalStatus status, @Size(max = 500) String notes) {}
    public record OwnerVerificationRequest(@NotNull VerificationStatus status, @Size(max = 500) String notes) {}
    public record AccountStatusRequest(boolean active, @Size(max = 500) String reason) {}

    // --- Dashboards ---
    public record ChartPoint(String label, BigDecimal value, long count) {}

    public record FarmerDashboardDto(
            long totalBookings, long activeBookings, long completedBookings,
            BigDecimal totalSpent, BigDecimal estimatedSavings,
            List<ChartPoint> spendingByMonth, List<BookingDto> recentBookings
    ) {}

    public record OwnerDashboardDto(
            long totalMachinery, long approvedMachinery, long pendingRequests,
            long activeRentals, long completedRentals,
            BigDecimal totalEarnings, BigDecimal utilizationPercent,
            List<ChartPoint> earningsByMonth, List<BookingDto> recentRequests
    ) {}

    public record AdminDashboardDto(
            long totalFarmers, long totalOwners, long pendingOwnerVerifications,
            long totalMachinery, long pendingMachineryApprovals,
            long totalBookings, long openComplaints, BigDecimal totalGrossVolume,
            List<ChartPoint> demandByDistrict, List<ChartPoint> demandByCategory,
            List<ChartPoint> monthlyTrends, Map<String, Long> bookingsByStatus
    ) {}
}
