# AgriSync Algorithms & Cost Calculation

## 1. Haversine Nearby Filter
Used strictly as a fast spatial pre-filter (5 / 10 / 25 / 50 / 100 km) and as a clearly labeled straight-line fallback when OSRM/OpenRouteService cannot be reached:

`a = sin²(Δφ/2) + cos(φ1)·cos(φ2)·sin²(Δλ/2)`  
`c = 2·atan2(√a, √(1−a))`  
`d = 6371.0088 × c` (km)

## 2. BigDecimal Cost Calculation
All currency math uses `java.math.BigDecimal` with `RoundingMode.HALF_UP` (scale 2 for INR, scale 3 for km):
- `PER_HOUR`: `base = unitPrice × durationHours`
- `PER_DAY`: `base = unitPrice × durationDays`
- `PER_ACRE`: `base = unitPrice × landSizeAcres`
- `billableDistanceKm`: `roadDistanceKm × 2` (`ROUND_TRIP`, default) or `roadDistanceKm × 1` (`ONE_WAY`)
- `transportCost = billableDistanceKm × transportChargePerKm`
- `totalCost = baseCost + transportCost + additionalCharges`
- Confirmed rates, billing mode, operator/fuel inclusion flags, and distances are snapshotted onto `bookings` at creation time.

## 3. Multi-Factor Recommendation Score
Candidates must pass category/activity mapping, `APPROVED` + `active` + `AVAILABLE`, radius filter, mandatory overlap/maintenance check, optional budget cap, and optional operator requirement.

`Total = 0.45 × Cost + 0.25 × Distance + 0.15 × Rating + 0.15 × Suitability`

- Cost score: `1 - (totalCost - minCost) / (maxCost - minCost)` (returns `1.0` when all costs tie / span is 0)
- Distance score: `1 - (distanceKm - minDist) / (maxDist - minDist)` (returns `1.0` when span is 0)
- Rating score: `averageRating / 5.0` or neutral `0.50` when unrated (`reviewCount == 0`)
- Suitability score: from MySQL `category_activity_mappings.suitability_score` (`0.0–1.0`)
- Tie-breaking: higher `totalScore`, lower `totalCost`, shorter `roadDistanceKm`, lower `machinery.id`.
