package com.agrisync.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Pure Haversine great-circle distance calculator for initial radius filtering
 * and explicitly-labeled fallback approximation when road routing is unavailable.
 */
public final class HaversineUtil {
    private static final double EARTH_RADIUS_KM = 6371.0088;

    private HaversineUtil() {}

    public static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double rLat1 = Math.toRadians(lat1);
        double rLat2 = Math.toRadians(lat2);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(rLat1) * Math.cos(rLat2)
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(Math.max(0.0, 1 - a)));
        return EARTH_RADIUS_KM * c;
    }

    public static BigDecimal distanceKm(BigDecimal lat1, BigDecimal lon1, BigDecimal lat2, BigDecimal lon2) {
        double km = distanceKm(lat1.doubleValue(), lon1.doubleValue(), lat2.doubleValue(), lon2.doubleValue());
        return BigDecimal.valueOf(km).setScale(3, RoundingMode.HALF_UP);
    }
}
