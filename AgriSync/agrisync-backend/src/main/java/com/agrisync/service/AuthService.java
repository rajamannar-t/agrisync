package com.agrisync.service;

import com.agrisync.dto.Dto.*;
import com.agrisync.entity.*;
import com.agrisync.exception.BadRequestException;
import com.agrisync.exception.ConflictException;
import com.agrisync.exception.ForbiddenException;
import com.agrisync.exception.ResourceNotFoundException;
import com.agrisync.repository.*;
import com.agrisync.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final FarmerProfileRepository farmerProfileRepository;
    private final OwnerProfileRepository ownerProfileRepository;
    private final DistrictRepository districtRepository;
    private final MandalRepository mandalRepository;
    private final VillageRepository villageRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;

    public AuthService(
            UserRepository userRepository,
            FarmerProfileRepository farmerProfileRepository,
            OwnerProfileRepository ownerProfileRepository,
            DistrictRepository districtRepository,
            MandalRepository mandalRepository,
            VillageRepository villageRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.farmerProfileRepository = farmerProfileRepository;
        this.ownerProfileRepository = ownerProfileRepository;
        this.districtRepository = districtRepository;
        this.mandalRepository = mandalRepository;
        this.villageRepository = villageRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (req.role() == UserRole.ADMIN) {
            throw new ForbiddenException("Administrator accounts cannot be self-registered.");
        }
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists.");
        }
        if (userRepository.existsByPhone(req.phone().trim())) {
            throw new ConflictException("An account with this phone number already exists.");
        }

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPhone(req.phone().trim());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(req.role());
        user.setPreferredLanguage("te".equalsIgnoreCase(req.preferredLanguage()) ? "te" : "en");
        user.setActive(true);
        user = userRepository.save(user);

        District district = req.districtId() != null ? districtRepository.findById(req.districtId()).orElse(null) : null;
        Mandal mandal = req.mandalId() != null ? mandalRepository.findById(req.mandalId()).orElse(null) : null;
        Village village = req.villageId() != null ? villageRepository.findById(req.villageId()).orElse(null) : null;

        if (req.role() == UserRole.FARMER) {
            FarmerProfile fp = new FarmerProfile();
            fp.setUser(user);
            fp.setDistrict(district);
            fp.setMandal(mandal);
            fp.setVillage(village);
            fp.setFarmAddress(req.address());
            fp.setLandSizeAcres(req.landSizeAcres() != null ? req.landSizeAcres() : BigDecimal.ONE);
            fp.setLatitude(req.latitude() != null ? req.latitude() : (village != null ? village.getLatitude() : null));
            fp.setLongitude(req.longitude() != null ? req.longitude() : (village != null ? village.getLongitude() : null));
            farmerProfileRepository.save(fp);
        } else {
            OwnerProfile op = new OwnerProfile();
            op.setUser(user);
            op.setBusinessName(req.businessName() != null ? req.businessName().trim() : user.getFullName());
            op.setDistrict(district);
            op.setMandal(mandal);
            op.setVillage(village);
            op.setAddress(req.address());
            op.setLatitude(req.latitude() != null ? req.latitude() : (village != null ? village.getLatitude() : null));
            op.setLongitude(req.longitude() != null ? req.longitude() : (village != null ? village.getLongitude() : null));
            op.setVerificationStatus(VerificationStatus.PENDING);
            ownerProfileRepository.save(op);
        }

        auditLogService.record(user, "USER_REGISTER", "USER", user.getId(), "Registered role=" + user.getRole());
        return new AuthResponse(jwtService.generateToken(user), toUserSummary(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase();
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, req.password()));
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadRequestException("Invalid email or password."));
        return new AuthResponse(jwtService.generateToken(user), toUserSummary(user));
    }

    @Transactional(readOnly = true)
    public UserSummary toUserSummary(User user) {
        FarmerProfileDto fpDto = null;
        OwnerProfileDto opDto = null;
        if (user.getRole() == UserRole.FARMER) {
            fpDto = farmerProfileRepository.findByUserId(user.getId()).map(fp -> new FarmerProfileDto(
                    fp.getDistrict() != null ? fp.getDistrict().getId() : null,
                    fp.getDistrict() != null ? fp.getDistrict().getName() : null,
                    fp.getMandal() != null ? fp.getMandal().getId() : null,
                    fp.getMandal() != null ? fp.getMandal().getName() : null,
                    fp.getVillage() != null ? fp.getVillage().getId() : null,
                    fp.getVillage() != null ? fp.getVillage().getName() : null,
                    fp.getFarmAddress(), fp.getLandSizeAcres(), fp.getLatitude(), fp.getLongitude()
            )).orElse(null);
        } else if (user.getRole() == UserRole.OWNER) {
            opDto = ownerProfileRepository.findByUserId(user.getId()).map(op -> new OwnerProfileDto(
                    op.getBusinessName(),
                    op.getDistrict() != null ? op.getDistrict().getId() : null,
                    op.getDistrict() != null ? op.getDistrict().getName() : null,
                    op.getMandal() != null ? op.getMandal().getId() : null,
                    op.getMandal() != null ? op.getMandal().getName() : null,
                    op.getVillage() != null ? op.getVillage().getId() : null,
                    op.getVillage() != null ? op.getVillage().getName() : null,
                    op.getAddress(), op.getLatitude(), op.getLongitude(),
                    op.getVerificationStatus(), op.getVerificationNotes(), op.getVerifiedAt()
            )).orElse(null);
        }
        return new UserSummary(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(),
                user.getRole(), user.getPreferredLanguage(), user.isActive(), user.getCreatedAt(), fpDto, opDto);
    }

    @Transactional
    public UserSummary updateProfile(User user, ProfileUpdateRequest req) {
        user.setFullName(req.fullName().trim());
        if (req.phone() != null && !req.phone().equals(user.getPhone())) {
            if (userRepository.existsByPhone(req.phone())) {
                throw new ConflictException("Phone number is already registered to another account.");
            }
            user.setPhone(req.phone());
        }
        if (req.preferredLanguage() != null) {
            user.setPreferredLanguage(req.preferredLanguage());
        }
        userRepository.save(user);

        District district = req.districtId() != null ? districtRepository.findById(req.districtId()).orElse(null) : null;
        Mandal mandal = req.mandalId() != null ? mandalRepository.findById(req.mandalId()).orElse(null) : null;
        Village village = req.villageId() != null ? villageRepository.findById(req.villageId()).orElse(null) : null;

        if (user.getRole() == UserRole.FARMER) {
            FarmerProfile fp = farmerProfileRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Farmer profile not found."));
            if (district != null) fp.setDistrict(district);
            if (mandal != null) fp.setMandal(mandal);
            if (village != null) fp.setVillage(village);
            if (req.address() != null) fp.setFarmAddress(req.address().trim());
            if (req.landSizeAcres() != null) fp.setLandSizeAcres(req.landSizeAcres());
            if (req.latitude() != null) fp.setLatitude(req.latitude());
            if (req.longitude() != null) fp.setLongitude(req.longitude());
            farmerProfileRepository.save(fp);
        } else if (user.getRole() == UserRole.OWNER) {
            OwnerProfile op = ownerProfileRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Owner profile not found."));
            if (req.businessName() != null) op.setBusinessName(req.businessName().trim());
            if (district != null) op.setDistrict(district);
            if (mandal != null) op.setMandal(mandal);
            if (village != null) op.setVillage(village);
            if (req.address() != null) op.setAddress(req.address().trim());
            if (req.latitude() != null) op.setLatitude(req.latitude());
            if (req.longitude() != null) op.setLongitude(req.longitude());
            ownerProfileRepository.save(op);
        }
        return toUserSummary(user);
    }
}
