package com.agrisync;

import com.agrisync.util.HaversineUtil;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class HaversineUtilTest {
    @Test
    void returnsZeroForIdenticalCoordinates() {
        double d = HaversineUtil.distanceKm(16.2428, 80.6400, 16.2428, 80.6400);
        assertEquals(0.0, d, 0.0001);
    }

    @Test
    void computesRealisticDistanceBetweenGunturAndTenali() {
        // Real Guntur -> Tenali distance is ~23 km straight-line
        double d = HaversineUtil.distanceKm(16.3067, 80.4365, 16.2428, 80.6400);
        assertTrue(d > 21.0 && d < 25.0, "Expected ~22.8 km, got " + d);
    }

    @Test
    void returnsScaledBigDecimal() {
        BigDecimal d = HaversineUtil.distanceKm(
                new BigDecimal("16.5062"), new BigDecimal("80.6480"),
                new BigDecimal("16.3067"), new BigDecimal("80.4365"));
        assertEquals(3, d.scale());
        assertTrue(d.doubleValue() > 28.0 && d.doubleValue() < 34.0);
    }
}
