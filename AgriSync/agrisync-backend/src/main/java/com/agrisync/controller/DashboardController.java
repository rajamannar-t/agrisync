package com.agrisync.controller;

import com.agrisync.dto.Dto.*;
import com.agrisync.security.CurrentUserProvider;
import com.agrisync.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class DashboardController {
    private final DashboardService dashboardService;
    private final CurrentUserProvider currentUserProvider;

    public DashboardController(DashboardService dashboardService, CurrentUserProvider currentUserProvider) {
        this.dashboardService = dashboardService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/farmer/dashboard")
    @PreAuthorize("hasRole('FARMER')")
    public ResponseEntity<FarmerDashboardDto> farmerDashboard() {
        return ResponseEntity.ok(dashboardService.farmerDashboard(currentUserProvider.getCurrentUser().getId()));
    }

    @GetMapping("/owner/dashboard")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<OwnerDashboardDto> ownerDashboard() {
        return ResponseEntity.ok(dashboardService.ownerDashboard(currentUserProvider.getCurrentUser().getId()));
    }

    @GetMapping("/admin/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminDashboardDto> adminDashboard() {
        return ResponseEntity.ok(dashboardService.adminDashboard());
    }
}
