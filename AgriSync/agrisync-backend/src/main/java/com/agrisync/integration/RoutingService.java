package com.agrisync.integration;

import com.agrisync.dto.Dto.RouteEstimateResponse;
import com.agrisync.util.HaversineUtil;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Road routing client supporting OSRM and OpenRouteService with strict timeouts,
 * caching, and transparent straight-line Haversine fallback when routing fails.
 */
@Service
public class RoutingService {
    private static final Logger log = LoggerFactory.getLogger(RoutingService.class);

    private final RestClient restClient;
    private final String provider;
    private final String osrmBaseUrl;
    private final String orsBaseUrl;
    private final String orsApiKey;

    public RoutingService(
            RestClient.Builder builder,
            @Value("${agrisync.routing.provider:osrm}") String provider,
            @Value("${agrisync.routing.osrm-base-url:https://router.project-osrm.org}") String osrmBaseUrl,
            @Value("${agrisync.routing.ors-base-url:https://api.openrouteservice.org}") String orsBaseUrl,
            @Value("${agrisync.routing.ors-api-key:}") String orsApiKey,
            @Value("${agrisync.routing.timeout-ms:5000}") int timeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeoutMs);
        factory.setReadTimeout(timeoutMs);
        this.restClient = builder.requestFactory(factory).build();
        this.provider = provider == null ? "osrm" : provider.trim().toLowerCase();
        this.osrmBaseUrl = osrmBaseUrl;
        this.orsBaseUrl = orsBaseUrl;
        this.orsApiKey = orsApiKey;
    }

    @Cacheable(value = "routes", key = "#fromLat.setScale(4, T(java.math.RoundingMode).HALF_UP) + ':' + #fromLng.setScale(4, T(java.math.RoundingMode).HALF_UP) + ':' + #toLat.setScale(4, T(java.math.RoundingMode).HALF_UP) + ':' + #toLng.setScale(4, T(java.math.RoundingMode).HALF_UP)")
    public RouteEstimateResponse estimateRoute(BigDecimal fromLat, BigDecimal fromLng, BigDecimal toLat, BigDecimal toLng) {
        try {
            if ("openrouteservice".equals(provider) && orsApiKey != null && !orsApiKey.isBlank()) {
                return callOpenRouteService(fromLat, fromLng, toLat, toLng);
            }
            return callOsrm(fromLat, fromLng, toLat, toLng);
        } catch (Exception ex) {
            log.warn("Road routing ({}) unavailable; falling back to straight-line Haversine approximation: {}", provider, ex.getMessage());
            return fallbackEstimate(fromLat, fromLng, toLat, toLng);
        }
    }

    private RouteEstimateResponse callOsrm(BigDecimal fromLat, BigDecimal fromLng, BigDecimal toLat, BigDecimal toLng) {
        String url = String.format("%s/route/v1/driving/%s,%s;%s,%s?overview=full&geometries=geojson",
                osrmBaseUrl.replaceAll("/+$", ""), fromLng, fromLat, toLng, toLat);
        JsonNode root = restClient.get().uri(url).retrieve().body(JsonNode.class);
        if (root == null || !"Ok".equalsIgnoreCase(root.path("code").asText()) || !root.path("routes").isArray() || root.path("routes").isEmpty()) {
            throw new IllegalStateException("OSRM returned no valid route");
        }
        JsonNode route = root.path("routes").get(0);
        BigDecimal distKm = BigDecimal.valueOf(route.path("distance").asDouble() / 1000.0).setScale(3, RoundingMode.HALF_UP);
        BigDecimal durMin = BigDecimal.valueOf(route.path("duration").asDouble() / 60.0).setScale(1, RoundingMode.HALF_UP);
        List<double[]> coords = parseGeoJsonCoords(route.path("geometry").path("coordinates"));
        return new RouteEstimateResponse(distKm, durMin, false, "OSRM", null, coords);
    }

    private RouteEstimateResponse callOpenRouteService(BigDecimal fromLat, BigDecimal fromLng, BigDecimal toLat, BigDecimal toLng) {
        String url = String.format("%s/v2/directions/driving-car?start=%s,%s&end=%s,%s",
                orsBaseUrl.replaceAll("/+$", ""), fromLng, fromLat, toLng, toLat);
        JsonNode root = restClient.get()
                .uri(url)
                .header("Authorization", orsApiKey)
                .retrieve()
                .body(JsonNode.class);
        if (root == null || !root.path("features").isArray() || root.path("features").isEmpty()) {
            throw new IllegalStateException("OpenRouteService returned no valid route");
        }
        JsonNode feature = root.path("features").get(0);
        JsonNode summary = feature.path("properties").path("summary");
        BigDecimal distKm = BigDecimal.valueOf(summary.path("distance").asDouble() / 1000.0).setScale(3, RoundingMode.HALF_UP);
        BigDecimal durMin = BigDecimal.valueOf(summary.path("duration").asDouble() / 60.0).setScale(1, RoundingMode.HALF_UP);
        List<double[]> coords = parseGeoJsonCoords(feature.path("geometry").path("coordinates"));
        return new RouteEstimateResponse(distKm, durMin, false, "OpenRouteService", null, coords);
    }

    private List<double[]> parseGeoJsonCoords(JsonNode node) {
        List<double[]> coords = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (JsonNode p : node) {
                if (p.isArray() && p.size() >= 2) {
                    // Convert GeoJSON [lng, lat] to Leaflet [lat, lng]
                    coords.add(new double[]{p.get(1).asDouble(), p.get(0).asDouble()});
                }
            }
        }
        return coords;
    }

    public RouteEstimateResponse fallbackEstimate(BigDecimal fromLat, BigDecimal fromLng, BigDecimal toLat, BigDecimal toLng) {
        BigDecimal straightKm = HaversineUtil.distanceKm(fromLat, fromLng, toLat, toLng);
        // Conservative rural transit speed approximation: ~25 km/h for tractors/implements
        BigDecimal approxMinutes = straightKm.compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO
                : straightKm.multiply(BigDecimal.valueOf(60))
                        .divide(BigDecimal.valueOf(25), 1, RoundingMode.HALF_UP);
        List<double[]> line = List.of(
                new double[]{fromLat.doubleValue(), fromLng.doubleValue()},
                new double[]{toLat.doubleValue(), toLng.doubleValue()}
        );
        return new RouteEstimateResponse(
                straightKm, approxMinutes, true, "HAVERSINE_FALLBACK",
                "Road routing service is temporarily unavailable. Distance shown is a straight-line approximation and transport cost is provisional.",
                line
        );
    }
}
