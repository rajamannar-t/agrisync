-- AgriSync V1 Initial Schema (MySQL 8.0+)
-- Strict relational schema with PKs, FKs, unique constraints, indexes, timestamps,
-- geographic coordinates, decimal money fields, and status columns.

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    preferred_language VARCHAR(5) NOT NULL DEFAULT 'en',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    suspended_reason VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_phone UNIQUE (phone),
    CONSTRAINT chk_users_role CHECK (role IN ('FARMER', 'OWNER', 'ADMIN')),
    INDEX idx_users_role_active (role, active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE districts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    state_name VARCHAR(80) NOT NULL DEFAULT 'Andhra Pradesh',
    name VARCHAR(100) NOT NULL,
    code VARCHAR(16) NOT NULL,
    latitude DECIMAL(10, 7) NULL,
    longitude DECIMAL(10, 7) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_districts_name UNIQUE (name),
    CONSTRAINT uk_districts_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE mandals (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    district_id BIGINT NOT NULL,
    name VARCHAR(120) NOT NULL,
    code VARCHAR(24) NULL,
    latitude DECIMAL(10, 7) NULL,
    longitude DECIMAL(10, 7) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_mandals_district_name UNIQUE (district_id, name),
    CONSTRAINT fk_mandals_district FOREIGN KEY (district_id) REFERENCES districts(id),
    INDEX idx_mandals_district (district_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE villages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    mandal_id BIGINT NOT NULL,
    name VARCHAR(140) NOT NULL,
    pincode VARCHAR(10) NULL,
    latitude DECIMAL(10, 7) NULL,
    longitude DECIMAL(10, 7) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_villages_mandal_name UNIQUE (mandal_id, name),
    CONSTRAINT fk_villages_mandal FOREIGN KEY (mandal_id) REFERENCES mandals(id),
    INDEX idx_villages_mandal (mandal_id),
    INDEX idx_villages_coords (latitude, longitude)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE farmer_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    district_id BIGINT NULL,
    mandal_id BIGINT NULL,
    village_id BIGINT NULL,
    farm_address VARCHAR(300) NULL,
    land_size_acres DECIMAL(8, 2) NOT NULL DEFAULT 1.00,
    latitude DECIMAL(10, 7) NULL,
    longitude DECIMAL(10, 7) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_farmer_profiles_user UNIQUE (user_id),
    CONSTRAINT fk_farmer_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_farmer_district FOREIGN KEY (district_id) REFERENCES districts(id),
    CONSTRAINT fk_farmer_mandal FOREIGN KEY (mandal_id) REFERENCES mandals(id),
    CONSTRAINT fk_farmer_village FOREIGN KEY (village_id) REFERENCES villages(id),
    CONSTRAINT chk_farmer_land_size CHECK (land_size_acres > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE owner_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    business_name VARCHAR(160) NULL,
    district_id BIGINT NULL,
    mandal_id BIGINT NULL,
    village_id BIGINT NULL,
    address VARCHAR(300) NULL,
    latitude DECIMAL(10, 7) NULL,
    longitude DECIMAL(10, 7) NULL,
    verification_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    verification_notes VARCHAR(500) NULL,
    verified_at TIMESTAMP NULL,
    verified_by BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_owner_profiles_user UNIQUE (user_id),
    CONSTRAINT fk_owner_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_owner_district FOREIGN KEY (district_id) REFERENCES districts(id),
    CONSTRAINT fk_owner_mandal FOREIGN KEY (mandal_id) REFERENCES mandals(id),
    CONSTRAINT fk_owner_village FOREIGN KEY (village_id) REFERENCES villages(id),
    CONSTRAINT fk_owner_verified_by FOREIGN KEY (verified_by) REFERENCES users(id),
    CONSTRAINT chk_owner_verification CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE machinery_categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    slug VARCHAR(100) NOT NULL,
    description VARCHAR(400) NULL,
    default_hours_per_acre DECIMAL(6, 2) NOT NULL DEFAULT 1.50,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_categories_name UNIQUE (name),
    CONSTRAINT uk_categories_slug UNIQUE (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE agricultural_activities (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    slug VARCHAR(100) NOT NULL,
    description VARCHAR(400) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_activities_name UNIQUE (name),
    CONSTRAINT uk_activities_slug UNIQUE (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE category_activity_mappings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_id BIGINT NOT NULL,
    activity_id BIGINT NOT NULL,
    suitability_score DECIMAL(4, 3) NOT NULL DEFAULT 0.800,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_cat_act UNIQUE (category_id, activity_id),
    CONSTRAINT fk_cam_category FOREIGN KEY (category_id) REFERENCES machinery_categories(id),
    CONSTRAINT fk_cam_activity FOREIGN KEY (activity_id) REFERENCES agricultural_activities(id),
    CONSTRAINT chk_suitability_range CHECK (suitability_score >= 0 AND suitability_score <= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Note: Intentionally excludes horsepower or other mechanical specs per platform design.
CREATE TABLE machinery (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    name VARCHAR(160) NOT NULL,
    short_description VARCHAR(500) NOT NULL,
    image_url VARCHAR(500) NULL,
    price DECIMAL(12, 2) NOT NULL,
    pricing_type VARCHAR(20) NOT NULL,
    transport_charge_per_km DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    operator_included BOOLEAN NOT NULL DEFAULT FALSE,
    fuel_included BOOLEAN NOT NULL DEFAULT FALSE,
    district_id BIGINT NOT NULL,
    mandal_id BIGINT NOT NULL,
    village_id BIGINT NOT NULL,
    latitude DECIMAL(10, 7) NOT NULL,
    longitude DECIMAL(10, 7) NOT NULL,
    availability_status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    approval_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    approval_notes VARCHAR(500) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    average_rating DECIMAL(3, 2) NULL,
    review_count INT NOT NULL DEFAULT 0,
    approved_at TIMESTAMP NULL,
    approved_by BIGINT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_machinery_owner FOREIGN KEY (owner_id) REFERENCES users(id),
    CONSTRAINT fk_machinery_category FOREIGN KEY (category_id) REFERENCES machinery_categories(id),
    CONSTRAINT fk_machinery_district FOREIGN KEY (district_id) REFERENCES districts(id),
    CONSTRAINT fk_machinery_mandal FOREIGN KEY (mandal_id) REFERENCES mandals(id),
    CONSTRAINT fk_machinery_village FOREIGN KEY (village_id) REFERENCES villages(id),
    CONSTRAINT fk_machinery_approved_by FOREIGN KEY (approved_by) REFERENCES users(id),
    CONSTRAINT chk_machinery_price CHECK (price > 0),
    CONSTRAINT chk_machinery_transport CHECK (transport_charge_per_km >= 0),
    CONSTRAINT chk_machinery_pricing_type CHECK (pricing_type IN ('PER_HOUR', 'PER_DAY', 'PER_ACRE')),
    CONSTRAINT chk_machinery_availability CHECK (availability_status IN ('AVAILABLE', 'UNAVAILABLE', 'MAINTENANCE')),
    CONSTRAINT chk_machinery_approval CHECK (approval_status IN ('PENDING', 'APPROVED', 'REJECTED')),
    INDEX idx_machinery_search (category_id, approval_status, active, availability_status),
    INDEX idx_machinery_location (district_id, mandal_id, village_id),
    INDEX idx_machinery_coords (latitude, longitude),
    INDEX idx_machinery_owner (owner_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE availability_slots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    machinery_id BIGINT NOT NULL,
    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    slot_type VARCHAR(20) NOT NULL,
    reason VARCHAR(255) NULL,
    booking_id BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_slot_machinery FOREIGN KEY (machinery_id) REFERENCES machinery(id),
    CONSTRAINT chk_slot_type CHECK (slot_type IN ('AVAILABLE', 'BOOKED', 'MAINTENANCE', 'UNAVAILABLE')),
    CONSTRAINT chk_slot_time_order CHECK (end_time > start_time),
    INDEX idx_slot_machinery_window (machinery_id, start_time, end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE bookings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reference_number VARCHAR(32) NOT NULL,
    farmer_id BIGINT NOT NULL,
    owner_id BIGINT NOT NULL,
    machinery_id BIGINT NOT NULL,
    activity_id BIGINT NULL,
    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    duration_hours DECIMAL(8, 2) NULL,
    duration_days DECIMAL(8, 2) NULL,
    land_size_acres DECIMAL(8, 2) NULL,
    pricing_type_snapshot VARCHAR(20) NOT NULL,
    unit_price_snapshot DECIMAL(12, 2) NOT NULL,
    transport_rate_per_km_snapshot DECIMAL(10, 2) NOT NULL,
    transport_billing_mode_snapshot VARCHAR(20) NOT NULL,
    operator_included_snapshot BOOLEAN NOT NULL,
    fuel_included_snapshot BOOLEAN NOT NULL,
    distance_km DECIMAL(10, 3) NOT NULL,
    billable_distance_km DECIMAL(10, 3) NOT NULL,
    distance_is_approximate BOOLEAN NOT NULL DEFAULT FALSE,
    routing_provider VARCHAR(40) NOT NULL,
    base_cost DECIMAL(12, 2) NOT NULL,
    transport_cost DECIMAL(12, 2) NOT NULL,
    additional_charges DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    total_cost DECIMAL(12, 2) NOT NULL,
    estimated_market_savings DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    farm_latitude DECIMAL(10, 7) NOT NULL,
    farm_longitude DECIMAL(10, 7) NOT NULL,
    farm_address VARCHAR(300) NOT NULL,
    payment_method VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    farmer_notes VARCHAR(500) NULL,
    owner_notes VARCHAR(500) NULL,
    cancellation_reason VARCHAR(500) NULL,
    cancelled_by BIGINT NULL,
    idempotency_key VARCHAR(80) NULL,
    expires_at DATETIME NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_bookings_ref UNIQUE (reference_number),
    CONSTRAINT uk_bookings_idempotency UNIQUE (idempotency_key),
    CONSTRAINT fk_booking_farmer FOREIGN KEY (farmer_id) REFERENCES users(id),
    CONSTRAINT fk_booking_owner FOREIGN KEY (owner_id) REFERENCES users(id),
    CONSTRAINT fk_booking_machinery FOREIGN KEY (machinery_id) REFERENCES machinery(id),
    CONSTRAINT fk_booking_activity FOREIGN KEY (activity_id) REFERENCES agricultural_activities(id),
    CONSTRAINT fk_booking_cancelled_by FOREIGN KEY (cancelled_by) REFERENCES users(id),
    CONSTRAINT chk_booking_time_order CHECK (end_time > start_time),
    CONSTRAINT chk_booking_total CHECK (total_cost >= 0),
    CONSTRAINT chk_booking_payment_method CHECK (payment_method IN ('CASH_ON_SERVICE', 'SIMULATED_UPI')),
    CONSTRAINT chk_booking_status CHECK (status IN ('PENDING', 'CONFIRMED', 'REJECTED', 'DISPATCHED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED', 'EXPIRED')),
    INDEX idx_booking_farmer (farmer_id, status),
    INDEX idx_booking_owner (owner_id, status),
    INDEX idx_booking_machinery_window (machinery_id, status, start_time, end_time),
    INDEX idx_booking_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE availability_slots
    ADD CONSTRAINT fk_slot_booking FOREIGN KEY (booking_id) REFERENCES bookings(id);

CREATE TABLE payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    transaction_reference VARCHAR(64) NOT NULL,
    method VARCHAR(20) NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    simulated BOOLEAN NOT NULL DEFAULT TRUE,
    paid_at TIMESTAMP NULL,
    notes VARCHAR(300) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_payments_booking UNIQUE (booking_id),
    CONSTRAINT uk_payments_tx_ref UNIQUE (transaction_reference),
    CONSTRAINT fk_payment_booking FOREIGN KEY (booking_id) REFERENCES bookings(id),
    CONSTRAINT chk_payment_method CHECK (method IN ('CASH_ON_SERVICE', 'SIMULATED_UPI')),
    CONSTRAINT chk_payment_status CHECK (status IN ('PENDING', 'COMPLETED', 'FAILED')),
    CONSTRAINT chk_payment_amount CHECK (amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    machinery_id BIGINT NOT NULL,
    farmer_id BIGINT NOT NULL,
    rating INT NOT NULL,
    comment VARCHAR(1000) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_reviews_booking UNIQUE (booking_id),
    CONSTRAINT fk_review_booking FOREIGN KEY (booking_id) REFERENCES bookings(id),
    CONSTRAINT fk_review_machinery FOREIGN KEY (machinery_id) REFERENCES machinery(id),
    CONSTRAINT fk_review_farmer FOREIGN KEY (farmer_id) REFERENCES users(id),
    CONSTRAINT chk_review_rating CHECK (rating BETWEEN 1 AND 5),
    INDEX idx_review_machinery (machinery_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    message VARCHAR(600) NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    reference_type VARCHAR(40) NULL,
    reference_id BIGINT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users(id),
    INDEX idx_notifications_user_read (user_id, is_read, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE complaints (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reporter_id BIGINT NOT NULL,
    booking_id BIGINT NULL,
    machinery_id BIGINT NULL,
    subject VARCHAR(160) NOT NULL,
    description VARCHAR(1500) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    resolution_notes VARCHAR(1000) NULL,
    resolved_by BIGINT NULL,
    resolved_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_complaint_reporter FOREIGN KEY (reporter_id) REFERENCES users(id),
    CONSTRAINT fk_complaint_booking FOREIGN KEY (booking_id) REFERENCES bookings(id),
    CONSTRAINT fk_complaint_machinery FOREIGN KEY (machinery_id) REFERENCES machinery(id),
    CONSTRAINT fk_complaint_resolved_by FOREIGN KEY (resolved_by) REFERENCES users(id),
    CONSTRAINT chk_complaint_status CHECK (status IN ('OPEN', 'IN_REVIEW', 'RESOLVED', 'DISMISSED')),
    INDEX idx_complaints_status (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_user_id BIGINT NULL,
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id BIGINT NULL,
    details VARCHAR(1000) NULL,
    ip_address VARCHAR(64) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_actor FOREIGN KEY (actor_user_id) REFERENCES users(id),
    INDEX idx_audit_entity (entity_type, entity_id),
    INDEX idx_audit_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
