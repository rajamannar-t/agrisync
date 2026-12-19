package com.agrisync;

import com.agrisync.dto.Dto.CostBreakdownDto;
import com.agrisync.dto.Dto.RouteEstimateResponse;
import com.agrisync.entity.Machinery;
import com.agrisync.entity.PricingType;
import com.agrisync.exception.BadRequestException;
import com.agrisync.optimization.CostCalculationService;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CostCalculationServiceTest {
    private Machinery machine(PricingType type, String price, String perKm, boolean op, boolean fuel) {
        Machinery m = new Machinery();
        m.setName("Test Machine");
        m.setPricingType(type);
        m.setPrice(new BigDecimal(price));
        m.setTransportChargePerKm(new BigDecimal(perKm));
        m.setOperatorIncluded(op);
        m.setFuelIncluded(fuel);
        return m;
    }

    private RouteEstimateResponse route(String km, boolean approx) {
        return new RouteEstimateResponse(new BigDecimal(km), new BigDecimal("20.0"), approx,
                approx ? "HAVERSINE_FALLBACK" : "OSRM", approx ? "Approx" : null, List.of());
    }

    @Test
    void calculatesHourlyWithRoundTripTransportUsingBigDecimal() {
        CostCalculationService svc = new CostCalculationService("ROUND_TRIP");
        Machinery m = machine(PricingType.PER_HOUR, "650.00", "20.00", true, false);
        CostBreakdownDto out = svc.calculate(m, route("10.000", false),
                new BigDecimal("3"), null, null, new BigDecimal("100.00"));

        assertEquals(new BigDecimal("1950.00"), out.baseCost());
        assertEquals(new BigDecimal("20.000"), out.billableDistanceKm());
        assertEquals(new BigDecimal("400.00"), out.transportCost());
        assertEquals(new BigDecimal("2450.00"), out.totalCost());
        assertTrue(out.operatorArrangement().contains("Included"));
        assertTrue(out.fuelArrangement().contains("farmer arranges"));
    }

    @Test
    void calculatesPerAcreWithOneWayTransport() {
        CostCalculationService svc = new CostCalculationService("ONE_WAY");
        Machinery m = machine(PricingType.PER_ACRE, "1200.00", "15.00", false, true);
        CostBreakdownDto out = svc.calculate(m, route("8.000", true),
                null, null, new BigDecimal("2.5"), BigDecimal.ZERO);

        assertEquals(new BigDecimal("3000.00"), out.baseCost());
        assertEquals(new BigDecimal("8.000"), out.billableDistanceKm());
        assertEquals(new BigDecimal("120.00"), out.transportCost());
        assertEquals(new BigDecimal("3120.00"), out.totalCost());
        assertTrue(out.distanceIsApproximate());
    }

    @Test
    void rejectsZeroOrMissingDuration() {
        CostCalculationService svc = new CostCalculationService("ROUND_TRIP");
        Machinery m = machine(PricingType.PER_DAY, "3000.00", "15.00", true, true);
        assertThrows(BadRequestException.class, () -> svc.calculate(m, route("5.000", false), null, BigDecimal.ZERO, null, null));
    }
}
