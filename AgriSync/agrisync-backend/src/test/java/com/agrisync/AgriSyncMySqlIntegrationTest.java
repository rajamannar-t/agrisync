package com.agrisync;

import com.agrisync.dto.Dto.*;
import com.agrisync.entity.*;
import com.agrisync.repository.*;
import com.agrisync.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Full MySQL 8.0 integration test validating Flyway migrations, Hibernate ddl-auto=validate,
 * unique constraints, and concurrent double-booking prevention via PESSIMISTIC_WRITE.
 * Enable locally when Docker is available with: RUN_MYSQL_IT=true mvn test
 */
@Testcontainers
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "RUN_MYSQL_IT", matches = "true")
class AgriSyncMySqlIntegrationTest {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0.36")
            .withDatabaseName("agrisync_db")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void registerProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("spring.flyway.enabled", () -> "true");
    }

    @Autowired DistrictRepository districtRepository;
    @Autowired MachineryCategoryRepository categoryRepository;
    @Autowired AuthService authService;
    @Autowired MachineryService machineryService;
    @Autowired BookingService bookingService;
    @Autowired ReviewService reviewService;
    @Autowired UserRepository userRepository;
    @Autowired MandalRepository mandalRepository;
    @Autowired VillageRepository villageRepository;

    @Test
    void fullWorkflowAndConcurrentBookingLockingOnMySql() throws Exception {
        assertEquals(26, districtRepository.count());
        assertEquals(12, categoryRepository.count());

        Village v = villageRepository.findAll().stream()
                .filter(x -> x.getLatitude() != null).findFirst().orElseThrow();
        Mandal md = v.getMandal();
        District d = md.getDistrict();
        MachineryCategory cat = categoryRepository.findAll().get(0);

        AuthResponse ownerAuth = authService.register(new RegisterRequest(
                "IT Owner", "it.owner@agrisync.test", "9123456780", "StrongPass@1", UserRole.OWNER,
                "en", d.getId(), md.getId(), v.getId(), "Main Rd", null, "IT Fleet", v.getLatitude(), v.getLongitude()));
        User owner = userRepository.findById(ownerAuth.user().id()).orElseThrow();

        MachineryDto m = machineryService.create(owner, new MachineryUpsertRequest(
                "IT Tractor", cat.getId(), "Reliable tractor", null,
                new BigDecimal("600.00"), PricingType.PER_HOUR, new BigDecimal("20.00"),
                true, false, d.getId(), md.getId(), v.getId(),
                v.getLatitude(), v.getLongitude(), AvailabilityStatus.AVAILABLE));

        User admin = new User(); admin.setFullName("IT Admin"); admin.setEmail("it.admin@agrisync.test");
        admin.setPhone("9123456789"); admin.setPasswordHash("x"); admin.setRole(UserRole.ADMIN); admin = userRepository.save(admin);
        machineryService.decideApproval(admin, m.id(), new ApprovalDecisionRequest(ApprovalStatus.APPROVED, "OK"));

        AuthResponse f1Auth = authService.register(new RegisterRequest(
                "Farmer One", "it.f1@agrisync.test", "9223456781", "StrongPass@1", UserRole.FARMER,
                "en", d.getId(), md.getId(), v.getId(), "Plot 1", new BigDecimal("2.0"), null, v.getLatitude(), v.getLongitude()));
        AuthResponse f2Auth = authService.register(new RegisterRequest(
                "Farmer Two", "it.f2@agrisync.test", "9223456782", "StrongPass@1", UserRole.FARMER,
                "en", d.getId(), md.getId(), v.getId(), "Plot 2", new BigDecimal("2.0"), null, v.getLatitude(), v.getLongitude()));
        User f1 = userRepository.findById(f1Auth.user().id()).orElseThrow();
        User f2 = userRepository.findById(f2Auth.user().id()).orElseThrow();

        LocalDateTime start = LocalDateTime.now().plusDays(3).withHour(8).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(4);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch latch = new CountDownLatch(1);
        Callable<Boolean> task1 = () -> { latch.await(); try { bookingService.createBooking(f1, new CreateBookingRequest(m.id(), null, start, end, new BigDecimal("4"), null, null, v.getLatitude(), v.getLongitude(), "Plot 1", PaymentMethod.CASH_ON_SERVICE, null, "idem-1"), null); return true; } catch (Exception e) { return false; } };
        Callable<Boolean> task2 = () -> { latch.await(); try { bookingService.createBooking(f2, new CreateBookingRequest(m.id(), null, start, end, new BigDecimal("4"), null, null, v.getLatitude(), v.getLongitude(), "Plot 2", PaymentMethod.SIMULATED_UPI, null, "idem-2"), null); return true; } catch (Exception e) { return false; } };

        Future<Boolean> r1 = pool.submit(task1);
        Future<Boolean> r2 = pool.submit(task2);
        latch.countDown();
        int successes = (r1.get() ? 1 : 0) + (r2.get() ? 1 : 0);
        pool.shutdown();

        assertEquals(1, successes, "Exactly one concurrent booking should succeed under MySQL pessimistic locking");
    }
}
