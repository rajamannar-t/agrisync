package com.agrisync;

import com.agrisync.dto.Dto.RegisterRequest;
import com.agrisync.entity.UserRole;
import com.agrisync.exception.ConflictException;
import com.agrisync.exception.ForbiddenException;
import com.agrisync.repository.*;
import com.agrisync.security.JwtService;
import com.agrisync.service.AuditLogService;
import com.agrisync.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock UserRepository userRepository;
    @Mock FarmerProfileRepository farmerProfileRepository;
    @Mock OwnerProfileRepository ownerProfileRepository;
    @Mock DistrictRepository districtRepository;
    @Mock MandalRepository mandalRepository;
    @Mock VillageRepository villageRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AuthenticationManager authenticationManager;
    @Mock JwtService jwtService;
    @Mock AuditLogService auditLogService;

    @InjectMocks AuthService authService;

    @Test
    void blocksAdminSelfRegistration() {
        RegisterRequest req = new RegisterRequest("Bad Actor", "a@b.com", "9876543210",
                "Secret@123", UserRole.ADMIN, "en", null, null, null, null, BigDecimal.ONE, null, null, null);
        assertThrows(ForbiddenException.class, () -> authService.register(req));
        verifyNoInteractions(userRepository);
    }

    @Test
    void rejectsDuplicateEmail() {
        RegisterRequest req = new RegisterRequest("Farmer One", "dup@example.com", "9876543210",
                "Secret@123", UserRole.FARMER, "te", null, null, null, null, BigDecimal.ONE, null, null, null);
        when(userRepository.existsByEmailIgnoreCase("dup@example.com")).thenReturn(true);
        assertThrows(ConflictException.class, () -> authService.register(req));
    }
}
