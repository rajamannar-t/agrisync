package com.agrisync.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "category_activity_mappings")
public class CategoryActivityMapping {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private MachineryCategory category;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "activity_id", nullable = false)
    private AgriculturalActivity activity;

    @Column(name = "suitability_score", nullable = false, precision = 4, scale = 3)
    private BigDecimal suitabilityScore = new BigDecimal("0.800");

    @Column(name = "is_primary", nullable = false)
    private boolean primary = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() { createdAt = Instant.now(); }

    public Long getId() { return id; }
    public MachineryCategory getCategory() { return category; }
    public void setCategory(MachineryCategory category) { this.category = category; }
    public AgriculturalActivity getActivity() { return activity; }
    public void setActivity(AgriculturalActivity activity) { this.activity = activity; }
    public BigDecimal getSuitabilityScore() { return suitabilityScore; }
    public void setSuitabilityScore(BigDecimal suitabilityScore) { this.suitabilityScore = suitabilityScore; }
    public boolean isPrimary() { return primary; }
    public void setPrimary(boolean primary) { this.primary = primary; }
}
