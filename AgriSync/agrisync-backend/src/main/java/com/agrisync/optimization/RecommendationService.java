package com.agrisync.optimization;

import com.agrisync.dto.Dto.*;
import com.agrisync.entity.*;
import com.agrisync.exception.BadRequestException;
import com.agrisync.integration.RoutingService;
import com.agrisync.repository.AvailabilitySlotRepository;
import com.agrisync.repository.BookingRepository;
import com.agrisync.repository.CategoryActivityMappingRepository;
import com.agrisync.repository.MachineryRepository;
import com.agrisync.util.HaversineUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.*;

/**
 * Deterministic multi-factor recommendation engine:
 *   Score = 0.45 * Cost + 0.25 * Distance + 0.15 * Rating + 0.15 * Suitability
 * Each sub-score is normalized to [0, 1]. Lower total cost and shorter distance score higher.
 * Unrated machinery receives a neutral 0.50 rating score. Ties and divide-by-zero are handled deterministically.
 */
@Service
public class RecommendationService {
    public static final double WEIGHT_COST = 0.45;
    public static final double WEIGHT_DISTANCE = 0.25;
    public static final double WEIGHT_RATING = 0.15;
    public static final double WEIGHT_SUITABILITY = 0.15;
    public static final double NEUTRAL_RATING_SCORE = 0.50;

    public static final List<BookingStatus> BLOCKING_BOOKING_STATUSES = List.of(
            BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.DISPATCHED, BookingStatus.IN_PROGRESS
    );
    public static final List<SlotType> BLOCKING_SLOT_TYPES = List.of(
            SlotType.BOOKED, SlotType.MAINTENANCE, SlotType.UNAVAILABLE
    );

    private final MachineryRepository machineryRepository;
    private final CategoryActivityMappingRepository mappingRepository;
    private final BookingRepository bookingRepository;
    private final AvailabilitySlotRepository slotRepository;
    private final RoutingService routingService;
    private final CostCalculationService costService;

    public RecommendationService(
            MachineryRepository machineryRepository,
            CategoryActivityMappingRepository mappingRepository,
            BookingRepository bookingRepository,
            AvailabilitySlotRepository slotRepository,
            RoutingService routingService,
            CostCalculationService costService) {
        this.machineryRepository = machineryRepository;
        this.mappingRepository = mappingRepository;
        this.bookingRepository = bookingRepository;
        this.slotRepository = slotRepository;
        this.routingService = routingService;
        this.costService = costService;
    }

    @Transactional(readOnly = true)
    public RecommendationResponse recommend(RecommendationRequest req) {
        if (!req.endTime().isAfter(req.startTime())) {
            throw new BadRequestException("End time must be after start time.");
        }

        Map<Long, BigDecimal> suitabilityByCategory = resolveSuitability(req.categoryId(), req.activityId());
        List<Machinery> pool = machineryRepository.findByApprovalStatusAndActiveTrueAndAvailabilityStatus(
                ApprovalStatus.APPROVED, AvailabilityStatus.AVAILABLE);

        BigDecimal inferredHours = req.durationHours() != null
                ? req.durationHours()
                : BigDecimal.valueOf(Math.max(0.5, Duration.between(req.startTime(), req.endTime()).toMinutes() / 60.0))
                        .setScale(2, RoundingMode.HALF_UP);
        BigDecimal inferredDays = req.durationDays() != null
                ? req.durationDays()
                : inferredHours.divide(BigDecimal.valueOf(8), 2, RoundingMode.HALF_UP).max(new BigDecimal("0.50"));

        int evaluated = 0;
        int excludedAvailability = 0;
        int excludedBudgetOrOp = 0;
        List<Candidate> candidates = new ArrayList<>();

        for (Machinery m : pool) {
            if (!suitabilityByCategory.isEmpty() && !suitabilityByCategory.containsKey(m.getCategory().getId())) {
                continue;
            }
            double straightKm = HaversineUtil.distanceKm(
                    req.farmLatitude().doubleValue(), req.farmLongitude().doubleValue(),
                    m.getLatitude().doubleValue(), m.getLongitude().doubleValue());
            if (straightKm > req.radiusKm()) {
                continue;
            }
            evaluated++;

            if (Boolean.TRUE.equals(req.operatorRequired()) && !m.isOperatorIncluded()) {
                excludedBudgetOrOp++;
                continue;
            }

            boolean bookingConflict = bookingRepository.existsOverlappingBooking(
                    m.getId(), req.startTime(), req.endTime(), BLOCKING_BOOKING_STATUSES);
            boolean slotConflict = !slotRepository.findOverlappingBlockingSlots(
                    m.getId(), req.startTime(), req.endTime(), BLOCKING_SLOT_TYPES).isEmpty();
            if (bookingConflict || slotConflict) {
                excludedAvailability++;
                continue;
            }

            RouteEstimateResponse route = routingService.estimateRoute(
                    m.getLatitude(), m.getLongitude(), req.farmLatitude(), req.farmLongitude());

            BigDecimal effectiveAcres = req.landSizeAcres() != null ? req.landSizeAcres() : BigDecimal.ONE;
            CostBreakdownDto cost = costService.calculate(
                    m, route, inferredHours, inferredDays, effectiveAcres, BigDecimal.ZERO);

            if (req.maxBudget() != null && cost.totalCost().compareTo(req.maxBudget()) > 0) {
                excludedBudgetOrOp++;
                continue;
            }

            double suitability = suitabilityByCategory.isEmpty()
                    ? 1.0
                    : suitabilityByCategory.getOrDefault(m.getCategory().getId(), 0.7).doubleValue();
            candidates.add(new Candidate(m, cost, route, suitability));
        }

        if (candidates.isEmpty()) {
            return new RecommendationResponse(null, null, null, null, List.of(), evaluated, excludedAvailability, excludedBudgetOrOp);
        }

        List<RankedMachineryDto> ranked = scoreCandidates(candidates);

        RankedMachineryDto bestOverall = ranked.get(0);
        RankedMachineryDto mostAffordable = ranked.stream()
                .min(Comparator.comparing((RankedMachineryDto r) -> r.costBreakdown().totalCost())
                        .thenComparing(r -> r.costBreakdown().roadDistanceKm())
                        .thenComparing(r -> r.machinery().id()))
                .orElse(null);
        RankedMachineryDto nearestAvailable = ranked.stream()
                .min(Comparator.comparing((RankedMachineryDto r) -> r.costBreakdown().roadDistanceKm())
                        .thenComparing(r -> r.costBreakdown().totalCost())
                        .thenComparing(r -> r.machinery().id()))
                .orElse(null);
        RankedMachineryDto highestRated = ranked.stream()
                .max(Comparator.comparingDouble(RankedMachineryDto::ratingScore)
                        .thenComparing(r -> r.machinery().reviewCount())
                        .thenComparing((RankedMachineryDto r) -> r.totalScore()))
                .orElse(null);

        List<RankedMachineryDto> enriched = ranked.stream().map(r -> {
            List<String> badges = new ArrayList<>();
            if (bestOverall != null && r.machinery().id().equals(bestOverall.machinery().id())) badges.add("Best Overall");
            if (mostAffordable != null && r.machinery().id().equals(mostAffordable.machinery().id())) badges.add("Most Affordable");
            if (nearestAvailable != null && r.machinery().id().equals(nearestAvailable.machinery().id())) badges.add("Nearest Available");
            if (highestRated != null && r.machinery().id().equals(highestRated.machinery().id())) badges.add("Highest Rated");
            String explanation = buildExplanation(r, badges);
            return new RankedMachineryDto(
                    r.machinery(), r.costBreakdown(), r.route(),
                    r.totalScore(), r.costScore(), r.distanceScore(), r.ratingScore(), r.suitabilityScore(),
                    r.unratedNeutral(), badges, explanation
            );
        }).toList();

        return new RecommendationResponse(
                findById(enriched, bestOverall),
                findById(enriched, mostAffordable),
                findById(enriched, nearestAvailable),
                findById(enriched, highestRated),
                enriched, evaluated, excludedAvailability, excludedBudgetOrOp
        );
    }

    /**
     * Pure scoring helper exposed for deterministic JUnit testing.
     */
    public List<RankedMachineryDto> scoreCandidates(List<Candidate> candidates) {
        BigDecimal minCost = candidates.stream().map(c -> c.cost().totalCost()).min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        BigDecimal maxCost = candidates.stream().map(c -> c.cost().totalCost()).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        BigDecimal minDist = candidates.stream().map(c -> c.cost().roadDistanceKm()).min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        BigDecimal maxDist = candidates.stream().map(c -> c.cost().roadDistanceKm()).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);

        double costSpan = maxCost.subtract(minCost).doubleValue();
        double distSpan = maxDist.subtract(minDist).doubleValue();

        List<RankedMachineryDto> scored = new ArrayList<>();
        for (Candidate c : candidates) {
            double costScore = costSpan <= 0.00001
                    ? 1.0
                    : clamp01(1.0 - (c.cost().totalCost().subtract(minCost).doubleValue() / costSpan));
            double distScore = distSpan <= 0.00001
                    ? 1.0
                    : clamp01(1.0 - (c.cost().roadDistanceKm().subtract(minDist).doubleValue() / distSpan));
            boolean unrated = c.machinery().getReviewCount() == 0 || c.machinery().getAverageRating() == null;
            double ratingScore = unrated
                    ? NEUTRAL_RATING_SCORE
                    : clamp01(c.machinery().getAverageRating().doubleValue() / 5.0);
            double suitScore = clamp01(c.suitability());

            double total = round4(
                    WEIGHT_COST * costScore
                    + WEIGHT_DISTANCE * distScore
                    + WEIGHT_RATING * ratingScore
                    + WEIGHT_SUITABILITY * suitScore
            );

            MachineryDto dto = toMachineryDto(c.machinery(), c.cost().roadDistanceKm().doubleValue(), c.cost().totalCost());
            scored.add(new RankedMachineryDto(
                    dto, c.cost(), c.route(), total,
                    round4(costScore), round4(distScore), round4(ratingScore), round4(suitScore),
                    unrated, List.of(), ""
            ));
        }

        scored.sort(Comparator.comparingDouble(RankedMachineryDto::totalScore).reversed()
                .thenComparing(r -> r.costBreakdown().totalCost())
                .thenComparing(r -> r.costBreakdown().roadDistanceKm())
                .thenComparing(r -> r.machinery().id()));
        return scored;
    }

    private Map<Long, BigDecimal> resolveSuitability(Long categoryId, Long activityId) {
        Map<Long, BigDecimal> map = new LinkedHashMap<>();
        if (activityId != null) {
            for (CategoryActivityMapping cam : mappingRepository.findByActivityId(activityId)) {
                if (categoryId == null || cam.getCategory().getId().equals(categoryId)) {
                    map.put(cam.getCategory().getId(), cam.getSuitabilityScore());
                }
            }
        } else if (categoryId != null) {
            map.put(categoryId, BigDecimal.ONE);
        }
        return map;
    }

    private String buildExplanation(RankedMachineryDto r, List<String> badges) {
        String distText = r.costBreakdown().distanceIsApproximate()
                ? r.costBreakdown().roadDistanceKm() + " km straight-line approx."
                : r.costBreakdown().roadDistanceKm() + " km by road";
        String ratingText = r.unratedNeutral()
                ? "new listing (neutral rating score applied)"
                : r.machinery().averageRating() + "/5 from " + r.machinery().reviewCount() + " review(s)";
        String lead = badges.isEmpty() ? "Ranked match" : String.join(" & ", badges);
        return lead + ": estimated total Rs. " + r.costBreakdown().totalCost()
                + " (includes Rs. " + r.costBreakdown().transportCost() + " "
                + r.costBreakdown().transportBillingMode().replace('_', ' ').toLowerCase()
                + " transport over " + distText + "), " + ratingText + ".";
    }

    private RankedMachineryDto findById(List<RankedMachineryDto> list, RankedMachineryDto target) {
        if (target == null) return null;
        return list.stream().filter(r -> r.machinery().id().equals(target.machinery().id())).findFirst().orElse(target);
    }

    private double clamp01(double v) { return Math.max(0.0, Math.min(1.0, v)); }
    private double round4(double v) { return BigDecimal.valueOf(v).setScale(4, RoundingMode.HALF_UP).doubleValue(); }

    public static MachineryDto toMachineryDto(Machinery m, Double distanceKm, BigDecimal estimatedTotal) {
        return new MachineryDto(
                m.getId(), m.getOwner().getId(), m.getOwner().getFullName(), null,
                m.getCategory().getId(), m.getCategory().getName(),
                m.getName(), m.getShortDescription(), m.getImageUrl(),
                m.getPrice(), m.getPricingType(), m.getTransportChargePerKm(),
                m.isOperatorIncluded(), m.isFuelIncluded(),
                m.getDistrict().getId(), m.getDistrict().getName(),
                m.getMandal().getId(), m.getMandal().getName(),
                m.getVillage().getId(), m.getVillage().getName(),
                m.getLatitude(), m.getLongitude(),
                m.getAvailabilityStatus(), m.getApprovalStatus(), m.getApprovalNotes(),
                m.isActive(), m.getAverageRating(), m.getReviewCount(),
                distanceKm, estimatedTotal, m.getCreatedAt()
        );
    }

    public record Candidate(Machinery machinery, CostBreakdownDto cost, RouteEstimateResponse route, double suitability) {}
}
