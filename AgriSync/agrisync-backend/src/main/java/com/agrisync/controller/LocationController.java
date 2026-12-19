package com.agrisync.controller;

import com.agrisync.dto.Dto.*;
import com.agrisync.service.LocationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/locations")
public class LocationController {
    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping("/districts")
    public ResponseEntity<List<DistrictDto>> getDistricts() {
        return ResponseEntity.ok(locationService.getDistricts());
    }

    @GetMapping("/districts/{id}/mandals")
    public ResponseEntity<List<MandalDto>> getMandals(@PathVariable Long id) {
        return ResponseEntity.ok(locationService.getMandals(id));
    }

    @GetMapping("/mandals/{id}/villages")
    public ResponseEntity<List<VillageDto>> getVillages(@PathVariable Long id) {
        return ResponseEntity.ok(locationService.getVillages(id));
    }
}
