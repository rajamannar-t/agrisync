package com.agrisync;

import com.agrisync.dto.Dto.CostBreakdownDto;
import com.agrisync.dto.Dto.RankedMachineryDto;
import com.agrisync.dto.Dto.RouteEstimateResponse;
import com.agrisync.entity.*;
import com.agrisync.optimization.RecommendationService;
import com.agrisync.optimization.RecommendationService.Candidate;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RecommendationServiceTest {
    private Candidate candidate(long id, String totalCost, String distKm, BigDecimal rating, int reviews, double suit) {
        User owner = new User(); owner.setId(1L); owner.setFullName("Owner");
        MachineryCategory cat = new MachineryCategory(); cat.setName("Tractor");
        District d = new District(); d.setName("Guntur");
        Mandal md = new Mandal(); md.setName("Tenali");
        Village v = new Village(); v.setName("Tenali");

        Machinery m = new Machinery();
        try { var f = Machinery.class.getDeclaredField("id"); f.setAccessible(true); f.set(m, id); } catch (Exception ignored) {}
        m.setOwner(owner); m.setCategory(cat); m.setDistrict(d); m.setMandal(md); m.setVillage(v);
        m.setName("Machine " + id);
        m.setPrice(new BigDecimal("500.00"));
        m.setPricingType(PricingType.PER_HOUR);
        m.setTransportChargePerKm(new BigDecimal("15.00"));
        m.setLatitude(new BigDecimal("16.2428")); m.setLongitude(new BigDecimal("80.6400"));
        m.setAverageRating(rating); m.setReviewCount(reviews);

        CostBreakdownDto cost = new CostBreakdownDto(id, m.getName(), PricingType.PER_HOUR,
                new BigDecimal("500.00"), new BigDecimal("2"), "hours", new BigDecimal("1000.00"),
                new BigDecimal(distKm), new BigDecimal(distKm).multiply(BigDecimal.valueOf(2)),
                "ROUND_TRIP", new BigDecimal("15.00"), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal(totalCost),
                true, "Included", false, "Farmer arranges", false, "OSRM", null, new BigDecimal("15"));
        RouteEstimateResponse route = new RouteEstimateResponse(new BigDecimal(distKm), new BigDecimal("15"), false, "OSRM", null, List.of());
        return new Candidate(m, cost, route, suit);
    }

    @Test
    void handlesIdenticalCostAndDistanceWithoutDivideByZero() {
        RecommendationService svc = new RecommendationService(null, null, null, null, null, null);
        List<RankedMachineryDto> out = svc.scoreCandidates(List.of(
                candidate(1L, "2000.00", "5.000", null, 0, 1.0),
                candidate(2L, "2000.00", "5.000", new BigDecimal("4.50"), 3, 1.0)
        ));
        assertEquals(2, out.size());
        assertEquals(2L, out.get(0).machinery().id());
        assertTrue(out.get(1).unratedNeutral());
        assertEquals(0.50, out.get(1).ratingScore(), 0.0001);
        assertEquals(1.0, out.get(0).costScore(), 0.0001);
    }

    @Test
    void ranksLowerTotalCostAndShorterDistanceHigher() {
        RecommendationService svc = new RecommendationService(null, null, null, null, null, null);
        List<RankedMachineryDto> out = svc.scoreCandidates(List.of(
                candidate(1L, "3000.00", "18.000", new BigDecimal("4.80"), 5, 0.9),
                candidate(2L, "1800.00", "4.000", new BigDecimal("4.20"), 4, 1.0)
        ));
        assertEquals(2L, out.get(0).machinery().id());
        assertTrue(out.get(0).totalScore() > out.get(1).totalScore());
    }
}
