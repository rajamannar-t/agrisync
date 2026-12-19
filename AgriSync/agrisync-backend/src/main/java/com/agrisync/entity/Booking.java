package com.agrisync.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reference_number", nullable = false, unique = true, length = 32)
    private String referenceNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_id", nullable = false)
    private User farmer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "machinery_id", nullable = false)
    private Machinery machinery;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "activity_id")
    private AgriculturalActivity activity;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(name = "duration_hours", precision = 8, scale = 2)
    private BigDecimal durationHours;

    @Column(name = "duration_days", precision = 8, scale = 2)
    private BigDecimal durationDays;

    @Column(name = "land_size_acres", precision = 8, scale = 2)
    private BigDecimal landSizeAcres;

    @Enumerated(EnumType.STRING)
    @Column(name = "pricing_type_snapshot", nullable = false, length = 20)
    private PricingType pricingTypeSnapshot;

    @Column(name = "unit_price_snapshot", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPriceSnapshot;

    @Column(name = "transport_rate_per_km_snapshot", nullable = false, precision = 10, scale = 2)
    private BigDecimal transportRatePerKmSnapshot;

    @Column(name = "transport_billing_mode_snapshot", nullable = false, length = 20)
    private String transportBillingModeSnapshot;

    @Column(name = "operator_included_snapshot", nullable = false)
    private boolean operatorIncludedSnapshot;

    @Column(name = "fuel_included_snapshot", nullable = false)
    private boolean fuelIncludedSnapshot;

    @Column(name = "distance_km", nullable = false, precision = 10, scale = 3)
    private BigDecimal distanceKm;

    @Column(name = "billable_distance_km", nullable = false, precision = 10, scale = 3)
    private BigDecimal billableDistanceKm;

    @Column(name = "distance_is_approximate", nullable = false)
    private boolean distanceIsApproximate = false;

    @Column(name = "routing_provider", nullable = false, length = 40)
    private String routingProvider;

    @Column(name = "base_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal baseCost;

    @Column(name = "transport_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal transportCost;

    @Column(name = "additional_charges", nullable = false, precision = 12, scale = 2)
    private BigDecimal additionalCharges = BigDecimal.ZERO;

    @Column(name = "total_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalCost;

    @Column(name = "estimated_market_savings", nullable = false, precision = 12, scale = 2)
    private BigDecimal estimatedMarketSavings = BigDecimal.ZERO;

    @Column(name = "farm_latitude", nullable = false, precision = 10, scale = 7)
    private BigDecimal farmLatitude;

    @Column(name = "farm_longitude", nullable = false, precision = 10, scale = 7)
    private BigDecimal farmLongitude;

    @Column(name = "farm_address", nullable = false, length = 300)
    private String farmAddress;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 20)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status = BookingStatus.PENDING;

    @Column(name = "farmer_notes", length = 500)
    private String farmerNotes;

    @Column(name = "owner_notes", length = 500)
    private String ownerNotes;

    @Column(name = "cancellation_reason", length = 500)
    private String cancellationReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cancelled_by")
    private User cancelledBy;

    @Column(name = "idempotency_key", unique = true, length = 80)
    private String idempotencyKey;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate
    void onUpdate() { updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getReferenceNumber() { return referenceNumber; }
    public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }
    public User getFarmer() { return farmer; }
    public void setFarmer(User farmer) { this.farmer = farmer; }
    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }
    public Machinery getMachinery() { return machinery; }
    public void setMachinery(Machinery machinery) { this.machinery = machinery; }
    public AgriculturalActivity getActivity() { return activity; }
    public void setActivity(AgriculturalActivity activity) { this.activity = activity; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public BigDecimal getDurationHours() { return durationHours; }
    public void setDurationHours(BigDecimal durationHours) { this.durationHours = durationHours; }
    public BigDecimal getDurationDays() { return durationDays; }
    public void setDurationDays(BigDecimal durationDays) { this.durationDays = durationDays; }
    public BigDecimal getLandSizeAcres() { return landSizeAcres; }
    public void setLandSizeAcres(BigDecimal landSizeAcres) { this.landSizeAcres = landSizeAcres; }
    public PricingType getPricingTypeSnapshot() { return pricingTypeSnapshot; }
    public void setPricingTypeSnapshot(PricingType pricingTypeSnapshot) { this.pricingTypeSnapshot = pricingTypeSnapshot; }
    public BigDecimal getUnitPriceSnapshot() { return unitPriceSnapshot; }
    public void setUnitPriceSnapshot(BigDecimal unitPriceSnapshot) { this.unitPriceSnapshot = unitPriceSnapshot; }
    public BigDecimal getTransportRatePerKmSnapshot() { return transportRatePerKmSnapshot; }
    public void setTransportRatePerKmSnapshot(BigDecimal transportRatePerKmSnapshot) { this.transportRatePerKmSnapshot = transportRatePerKmSnapshot; }
    public String getTransportBillingModeSnapshot() { return transportBillingModeSnapshot; }
    public void setTransportBillingModeSnapshot(String transportBillingModeSnapshot) { this.transportBillingModeSnapshot = transportBillingModeSnapshot; }
    public boolean isOperatorIncludedSnapshot() { return operatorIncludedSnapshot; }
    public void setOperatorIncludedSnapshot(boolean operatorIncludedSnapshot) { this.operatorIncludedSnapshot = operatorIncludedSnapshot; }
    public boolean isFuelIncludedSnapshot() { return fuelIncludedSnapshot; }
    public void setFuelIncludedSnapshot(boolean fuelIncludedSnapshot) { this.fuelIncludedSnapshot = fuelIncludedSnapshot; }
    public BigDecimal getDistanceKm() { return distanceKm; }
    public void setDistanceKm(BigDecimal distanceKm) { this.distanceKm = distanceKm; }
    public BigDecimal getBillableDistanceKm() { return billableDistanceKm; }
    public void setBillableDistanceKm(BigDecimal billableDistanceKm) { this.billableDistanceKm = billableDistanceKm; }
    public boolean isDistanceIsApproximate() { return distanceIsApproximate; }
    public void setDistanceIsApproximate(boolean distanceIsApproximate) { this.distanceIsApproximate = distanceIsApproximate; }
    public String getRoutingProvider() { return routingProvider; }
    public void setRoutingProvider(String routingProvider) { this.routingProvider = routingProvider; }
    public BigDecimal getBaseCost() { return baseCost; }
    public void setBaseCost(BigDecimal baseCost) { this.baseCost = baseCost; }
    public BigDecimal getTransportCost() { return transportCost; }
    public void setTransportCost(BigDecimal transportCost) { this.transportCost = transportCost; }
    public BigDecimal getAdditionalCharges() { return additionalCharges; }
    public void setAdditionalCharges(BigDecimal additionalCharges) { this.additionalCharges = additionalCharges; }
    public BigDecimal getTotalCost() { return totalCost; }
    public void setTotalCost(BigDecimal totalCost) { this.totalCost = totalCost; }
    public BigDecimal getEstimatedMarketSavings() { return estimatedMarketSavings; }
    public void setEstimatedMarketSavings(BigDecimal estimatedMarketSavings) { this.estimatedMarketSavings = estimatedMarketSavings; }
    public BigDecimal getFarmLatitude() { return farmLatitude; }
    public void setFarmLatitude(BigDecimal farmLatitude) { this.farmLatitude = farmLatitude; }
    public BigDecimal getFarmLongitude() { return farmLongitude; }
    public void setFarmLongitude(BigDecimal farmLongitude) { this.farmLongitude = farmLongitude; }
    public String getFarmAddress() { return farmAddress; }
    public void setFarmAddress(String farmAddress) { this.farmAddress = farmAddress; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; }
    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }
    public String getFarmerNotes() { return farmerNotes; }
    public void setFarmerNotes(String farmerNotes) { this.farmerNotes = farmerNotes; }
    public String getOwnerNotes() { return ownerNotes; }
    public void setOwnerNotes(String ownerNotes) { this.ownerNotes = ownerNotes; }
    public String getCancellationReason() { return cancellationReason; }
    public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }
    public User getCancelledBy() { return cancelledBy; }
    public void setCancelledBy(User cancelledBy) { this.cancelledBy = cancelledBy; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
