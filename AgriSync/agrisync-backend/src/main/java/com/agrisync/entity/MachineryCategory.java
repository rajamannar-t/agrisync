package com.agrisync.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "machinery_categories")
public class MachineryCategory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 100)
    private String slug;

    @Column(length = 400)
    private String description;

    @Column(name = "default_hours_per_acre", nullable = false, precision = 6, scale = 2)
    private BigDecimal defaultHoursPerAcre = new BigDecimal("1.50");

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate
    void onUpdate() { updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getDefaultHoursPerAcre() { return defaultHoursPerAcre; }
    public void setDefaultHoursPerAcre(BigDecimal defaultHoursPerAcre) { this.defaultHoursPerAcre = defaultHoursPerAcre; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
