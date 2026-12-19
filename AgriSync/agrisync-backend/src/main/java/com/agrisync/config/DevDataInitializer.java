package com.agrisync.config;

import com.agrisync.entity.*;
import com.agrisync.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Dev-only idempotent seed initializer (@Profile("dev")).
 * Runs ONLY when the users table is empty. Never deletes existing data.
 * Seeds 1 admin, 15 farmers, 15 owners, 42 machinery listings across 12 categories
 * and verified Andhra Pradesh districts/mandals/villages, plus sample bookings,
 * simulated payments, reviews, notifications, and complaints.
 */
@Component
@Profile("dev")
public class DevDataInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DevDataInitializer.class);

    private final UserRepository userRepository;
    private final FarmerProfileRepository farmerProfileRepository;
    private final OwnerProfileRepository ownerProfileRepository;
    private final MachineryCategoryRepository categoryRepository;
    private final DistrictRepository districtRepository;
    private final MandalRepository mandalRepository;
    private final VillageRepository villageRepository;
    private final MachineryRepository machineryRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final ReviewRepository reviewRepository;
    private final NotificationRepository notificationRepository;
    private final ComplaintRepository complaintRepository;
    private final PasswordEncoder passwordEncoder;

    private final boolean enabled;
    private final String adminEmail;
    private final String adminPassword;
    private final String devSeedPassword;

    public DevDataInitializer(
            UserRepository userRepository, FarmerProfileRepository farmerProfileRepository,
            OwnerProfileRepository ownerProfileRepository, MachineryCategoryRepository categoryRepository,
            DistrictRepository districtRepository, MandalRepository mandalRepository,
            VillageRepository villageRepository, MachineryRepository machineryRepository,
            BookingRepository bookingRepository, PaymentRepository paymentRepository,
            ReviewRepository reviewRepository, NotificationRepository notificationRepository,
            ComplaintRepository complaintRepository, PasswordEncoder passwordEncoder,
            @Value("${agrisync.dev.seed-enabled:true}") boolean enabled,
            @Value("${agrisync.dev.admin-email:admin@agrisync.in}") String adminEmail,
            @Value("${agrisync.dev.admin-password:}") String adminPassword,
            @Value("${agrisync.dev.seed-password:}") String devSeedPassword) {
        this.userRepository = userRepository;
        this.farmerProfileRepository = farmerProfileRepository;
        this.ownerProfileRepository = ownerProfileRepository;
        this.categoryRepository = categoryRepository;
        this.districtRepository = districtRepository;
        this.mandalRepository = mandalRepository;
        this.villageRepository = villageRepository;
        this.machineryRepository = machineryRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.reviewRepository = reviewRepository;
        this.notificationRepository = notificationRepository;
        this.complaintRepository = complaintRepository;
        this.passwordEncoder = passwordEncoder;
        this.enabled = enabled;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.devSeedPassword = devSeedPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled || userRepository.count() > 0) {
            return;
        }
        if (adminPassword.isBlank() || devSeedPassword.isBlank()) {
            log.warn("Dev seed skipped because AGRISYNC_ADMIN_PASSWORD or AGRISYNC_DEV_SEED_PASSWORD is empty.");
            return;
        }

        String adminHash = passwordEncoder.encode(adminPassword);
        String devHash = passwordEncoder.encode(devSeedPassword);

        User admin = saveUser("AgriSync Admin", adminEmail, "9000000001", adminHash, UserRole.ADMIN);

        List<District> districts = districtRepository.findByActiveTrueOrderByNameAsc();
        List<MachineryCategory> categories = categoryRepository.findByActiveTrueOrderByNameAsc();
        if (districts.isEmpty() || categories.isEmpty()) {
            log.warn("Reference data missing; ensure Flyway V2 migration has executed.");
            return;
        }

        Village gunturVillage = findAnyVillage("Tenali", "Guntur");
        String[] farmerNames = {
                "Ramesh Reddy", "Srinivas Rao", "Lakshmi Devi", "Venkatesh Naidu", "Padma Kumari",
                "Suresh Babu", "Kavitha Rani", "Nageswara Rao", "Anitha Reddy", "Prasad Varma",
                "Subba Rao", "Bhavani Devi", "Murali Krishna", "Sudha Rani", "Harish Kumar"
        };
        String[] ownerNames = {
                "Koteswara Machinery", "Godavari Agro Rentals", "Krishna Farm Fleet", "Palnadu Tractors",
                "Rayalaseema Implements", "Bapatla Agri Works", "Nellore Farm Hire", "Eluru Harvest Services",
                "Vijayawada Agro Center", "Ongole Tiller Hub", "Kurnool Field Gear", "Nandyal Crop Tech",
                "Tirupati Agro Hire", "Chittoor Farm Solutions", "Anakapalli Rentals"
        };

        List<User> farmers = new java.util.ArrayList<>();
        for (int i = 0; i < 15; i++) {
            User f = saveUser(farmerNames[i], "farmer" + (i + 1) + "@dev.agrisync.in",
                    String.format("98480%05d", 10001 + i), devHash, UserRole.FARMER);
            Village v = pickVillage(districts, i, gunturVillage);
            FarmerProfile fp = new FarmerProfile();
            fp.setUser(f);
            fp.setDistrict(v.getMandal().getDistrict());
            fp.setMandal(v.getMandal());
            fp.setVillage(v);
            fp.setFarmAddress(v.getName() + " Agricultural Belt, Andhra Pradesh");
            fp.setLandSizeAcres(BigDecimal.valueOf(1.5 + (i % 5) * 0.75));
            fp.setLatitude(v.getLatitude());
            fp.setLongitude(v.getLongitude());
            farmerProfileRepository.save(fp);
            farmers.add(f);
        }

        List<User> owners = new java.util.ArrayList<>();
        for (int i = 0; i < 15; i++) {
            User o = saveUser(ownerNames[i], "owner" + (i + 1) + "@dev.agrisync.in",
                    String.format("98490%05d", 20001 + i), devHash, UserRole.OWNER);
            Village v = pickVillage(districts, i, gunturVillage);
            OwnerProfile op = new OwnerProfile();
            op.setUser(o);
            op.setBusinessName(ownerNames[i]);
            op.setDistrict(v.getMandal().getDistrict());
            op.setMandal(v.getMandal());
            op.setVillage(v);
            op.setAddress(v.getName() + " Main Road, AP");
            op.setLatitude(v.getLatitude());
            op.setLongitude(v.getLongitude());
            op.setVerificationStatus(i < 13 ? VerificationStatus.VERIFIED : VerificationStatus.PENDING);
            if (i < 13) {
                op.setVerifiedBy(admin);
                op.setVerifiedAt(java.time.Instant.now());
            }
            ownerProfileRepository.save(op);
            owners.add(o);
        }

        // Seed 42 machinery listings across all 12 categories (strictly no mechanical specs)
        PricingType[] pTypes = PricingType.values();
        List<Machinery> seededMachinery = new java.util.ArrayList<>();
        for (int i = 0; i < 42; i++) {
            User owner = owners.get(i % owners.size());
            MachineryCategory cat = categories.get(i % categories.size());
            Village v = pickVillage(districts, i, gunturVillage);
            PricingType pt = pTypes[i % pTypes.length];
            BigDecimal basePrice = switch (pt) {
                case PER_HOUR -> BigDecimal.valueOf(550 + (i % 6) * 120);
                case PER_DAY -> BigDecimal.valueOf(2800 + (i % 5) * 450);
                case PER_ACRE -> BigDecimal.valueOf(1100 + (i % 5) * 250);
            };

            Machinery m = new Machinery();
            m.setOwner(owner);
            m.setCategory(cat);
            m.setName(v.getName() + " " + cat.getName() + " #" + (i + 1));
            m.setShortDescription("Well-maintained " + cat.getName().toLowerCase() + " available for individual farm rental in " + v.getMandal().getName() + " mandal.");
            m.setPrice(basePrice);
            m.setPricingType(pt);
            m.setTransportChargePerKm(BigDecimal.valueOf(15 + (i % 4) * 5));
            m.setOperatorIncluded(i % 3 != 0);
            m.setFuelIncluded(i % 4 == 0);
            m.setDistrict(v.getMandal().getDistrict());
            m.setMandal(v.getMandal());
            m.setVillage(v);
            m.setLatitude(v.getLatitude());
            m.setLongitude(v.getLongitude());
            m.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
            m.setApprovalStatus(i < 39 ? ApprovalStatus.APPROVED : ApprovalStatus.PENDING);
            m.setActive(true);
            if (i < 39) {
                m.setApprovedBy(admin);
                m.setApprovedAt(java.time.Instant.now());
            }
            seededMachinery.add(machineryRepository.save(m));
        }

        // Seed 6 sample bookings (3 completed with reviews, 1 confirmed, 1 pending, 1 cancelled)
        for (int i = 0; i < 6; i++) {
            User farmer = farmers.get(i);
            Machinery m = seededMachinery.get(i);
            Booking b = new Booking();
            b.setReferenceNumber("AGS-DEV-00" + (i + 1));
            b.setFarmer(farmer);
            b.setOwner(m.getOwner());
            b.setMachinery(m);
            b.setStartTime(LocalDateTime.now().plusDays(i < 3 ? -(10 - i * 2) : (2 + i)));
            b.setEndTime(b.getStartTime().plusHours(4));
            b.setDurationHours(new BigDecimal("4.00"));
            b.setDurationDays(new BigDecimal("0.50"));
            b.setLandSizeAcres(new BigDecimal("2.00"));
            b.setPricingTypeSnapshot(m.getPricingType());
            b.setUnitPriceSnapshot(m.getPrice());
            b.setTransportRatePerKmSnapshot(m.getTransportChargePerKm());
            b.setTransportBillingModeSnapshot("ROUND_TRIP");
            b.setOperatorIncludedSnapshot(m.isOperatorIncluded());
            b.setFuelIncludedSnapshot(m.isFuelIncluded());
            b.setDistanceKm(new BigDecimal("6.500"));
            b.setBillableDistanceKm(new BigDecimal("13.000"));
            b.setDistanceIsApproximate(true);
            b.setRoutingProvider("DEV_SEED_APPROX");
            BigDecimal baseCost = m.getPrice().multiply(new BigDecimal("2.00"));
            BigDecimal trCost = m.getTransportChargePerKm().multiply(new BigDecimal("13.000"));
            b.setBaseCost(baseCost);
            b.setTransportCost(trCost);
            b.setAdditionalCharges(BigDecimal.ZERO);
            b.setTotalCost(baseCost.add(trCost));
            b.setEstimatedMarketSavings(new BigDecimal("350.00"));
            b.setFarmLatitude(m.getLatitude());
            b.setFarmLongitude(m.getLongitude());
            b.setFarmAddress(m.getVillage().getName() + " Farm Plot, AP");
            b.setPaymentMethod(i % 2 == 0 ? PaymentMethod.CASH_ON_SERVICE : PaymentMethod.SIMULATED_UPI);
            b.setStatus(i < 3 ? BookingStatus.COMPLETED : (i == 3 ? BookingStatus.CONFIRMED : (i == 4 ? BookingStatus.PENDING : BookingStatus.CANCELLED)));
            b = bookingRepository.save(b);

            Payment p = new Payment();
            p.setBooking(b);
            p.setTransactionReference("DEV-TXN-00" + (i + 1));
            p.setMethod(b.getPaymentMethod());
            p.setAmount(b.getTotalCost());
            p.setSimulated(true);
            p.setStatus(i < 3 ? PaymentStatus.COMPLETED : PaymentStatus.PENDING);
            if (i < 3) p.setPaidAt(java.time.Instant.now());
            paymentRepository.save(p);

            if (i < 3) {
                Review r = new Review();
                r.setBooking(b);
                r.setMachinery(m);
                r.setFarmer(farmer);
                r.setRating(4 + (i % 2));
                r.setComment("Timely service and transparent pricing in " + m.getVillage().getName() + ".");
                reviewRepository.save(r);
                m.setAverageRating(BigDecimal.valueOf(r.getRating()).setScale(2));
                m.setReviewCount(1);
                machineryRepository.save(m);
            }
        }

        Notification n = new Notification();
        n.setUser(farmers.get(0));
        n.setTitle("Welcome to AgriSync (Dev Seed)");
        n.setMessage("Your development account is ready. Use Find Machinery to compare nearby rental rates.");
        n.setEventType("SYSTEM_WELCOME");
        notificationRepository.save(n);

        Complaint c = new Complaint();
        c.setReporter(farmers.get(1));
        c.setSubject("Sample dev complaint: schedule inquiry");
        c.setDescription("Development sample complaint verifying the admin complaint resolution queue.");
        c.setStatus(ComplaintStatus.OPEN);
        complaintRepository.save(c);

        log.info("Dev seed completed: 1 admin, 15 farmers, 15 owners, 42 machinery listings, 6 sample bookings.");
    }

    private User saveUser(String name, String email, String phone, String hash, UserRole role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPhone(phone);
        u.setPasswordHash(hash);
        u.setRole(role);
        u.setPreferredLanguage("en");
        u.setActive(true);
        return userRepository.save(u);
    }

    private Village findAnyVillage(String preferred, String fallback) {
        for (District d : districtRepository.findAll()) {
            for (Mandal m : mandalRepository.findByDistrictIdAndActiveTrueOrderByNameAsc(d.getId())) {
                for (Village v : villageRepository.findByMandalIdAndActiveTrueOrderByNameAsc(m.getId())) {
                    if (v.getName().equalsIgnoreCase(preferred) || v.getName().equalsIgnoreCase(fallback)) {
                        return v;
                    }
                }
            }
        }
        return villageRepository.findAll().get(0);
    }

    private Village pickVillage(List<District> districts, int idx, Village fallback) {
        List<Village> allWithCoords = villageRepository.findAll().stream()
                .filter(v -> v.getLatitude() != null && v.getLongitude() != null)
                .toList();
        if (allWithCoords.isEmpty()) return fallback;
        return allWithCoords.get(idx % allWithCoords.size());
    }
}
