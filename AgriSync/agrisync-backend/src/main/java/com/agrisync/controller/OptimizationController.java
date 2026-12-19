package com.agrisync.controller;

import com.agrisync.dto.Dto.*;
import com.agrisync.entity.Machinery;
import com.agrisync.exception.ResourceNotFoundException;
import com.agrisync.integration.RoutingService;
import com.agrisync.optimization.CostCalculationService;
import com.agrisync.optimization.RecommendationService;
import com.agrisync.repository.MachineryRepository;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class OptimizationController {
    private final RecommendationService recommendationService;
    private final CostCalculationService costService;
    private final RoutingService routingService;
    private final MachineryRepository machineryRepository;

    public OptimizationController(RecommendationService recommendationService, CostCalculationService costService,
                                  RoutingService routingService, MachineryRepository machineryRepository) {
        this.recommendationService = recommendationService;
        this.costService = costService;
        this.routingService = routingService;
        this.machineryRepository = machineryRepository;
    }

    @PostMapping("/recommendations")
    public ResponseEntity<RecommendationResponse> recommend(@Valid @RequestBody RecommendationRequest req) {
        return ResponseEntity.ok(recommendationService.recommend(req));
    }

    @PostMapping("/pricing/estimate")
    public ResponseEntity<CostBreakdownDto> estimateCost(@Valid @RequestBody PricingEstimateRequest req) {
        Machinery m = machineryRepository.findById(req.machineryId())
                .orElseThrow(() -> new ResourceNotFoundException("Machinery not found."));
        RouteEstimateResponse route = routingService.estimateRoute(
                m.getLatitude(), m.getLongitude(), req.farmLatitude(), req.farmLongitude());
        return ResponseEntity.ok(costService.calculate(
                m, route, req.durationHours(), req.durationDays(), req.landSizeAcres(), req.additionalCharges()));
    }

    @PostMapping("/routes/estimate")
    public ResponseEntity<RouteEstimateResponse> estimateRoute(@Valid @RequestBody RouteEstimateRequest req) {
        return ResponseEntity.ok(routingService.estimateRoute(req.fromLat(), req.fromLng(), req.toLat(), req.toLng()));
    }
}
