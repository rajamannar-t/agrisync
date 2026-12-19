# AgriSync REST API Reference

Base URL: `http://localhost:8080/api`  
Interactive Swagger UI: `http://localhost:8080/swagger-ui.html`  
OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## Auth
- `POST /api/auth/register` — Register `FARMER` or `OWNER` (`ADMIN` rejected with `403`).
- `POST /api/auth/login` — Authenticate and receive JWT bearer token.
- `GET /api/auth/me` — Fetch authenticated user summary and profile.
- `PUT /api/auth/profile` — Update user contact details, language (`en`/`te`), and AP location.

## Locations & Reference
- `GET /api/locations/districts` — All active Andhra Pradesh districts (26 seeded).
- `GET /api/locations/districts/{id}/mandals` — Mandals inside district.
- `GET /api/locations/mandals/{id}/villages` — Villages inside mandal.
- `GET /api/categories` — Active machinery categories (12 seeded).
- `GET /api/activities` — Agricultural activities with mapped category suitability scores.

## Machinery
- `GET /api/machinery` — Public search (approved & active only) by category, activity, district, operator, query.
- `GET /api/machinery/nearby?lat=&lng=&radiusKm=25` — Haversine nearby radius search.
- `GET /api/machinery/{id}` — Machinery details (strictly no horsepower or mechanical specs).
- `GET /api/machinery/{id}/availability` — Upcoming booked & maintenance slots.
- `GET /api/machinery/{id}/reviews` — Farmer reviews for listing.
- `GET /api/machinery/mine` (`OWNER`) — Owner's own listings.
- `POST /api/machinery` (`OWNER`/`ADMIN`) — Create listing (enters `PENDING` approval).
- `PUT /api/machinery/{id}` (`OWNER`/`ADMIN`) — Update listing.
- `DELETE /api/machinery/{id}` (`OWNER`/`ADMIN`) — Soft-deactivate listing.
- `POST /api/machinery/upload-image` (`OWNER`/`ADMIN`) — Multipart JPG/PNG/WebP upload (max 5 MB, magic-byte verified).
- `POST /api/machinery/{id}/availability` (`OWNER`/`ADMIN`) — Add maintenance/unavailable block.

## Optimization & Routing
- `POST /api/recommendations` — Filter, Haversine cull, road-route, BigDecimal cost, and score candidates.
- `POST /api/pricing/estimate` — Detailed BigDecimal cost breakdown for one machine.
- `POST /api/routes/estimate` — Road distance/duration/polyline via OSRM or OpenRouteService with Haversine fallback.

## Bookings & Payments
- `POST /api/bookings` (`FARMER`, supports `X-Idempotency-Key`) — Transactional booking with MySQL `PESSIMISTIC_WRITE` locking and immutable price snapshots.
- `GET /api/bookings` — Role-scoped booking list.
- `GET /api/bookings/{id}` — Access-controlled booking detail.
- `PATCH /api/bookings/{id}/status` (`OWNER`/`ADMIN`) — Validated status transitions.
- `POST /api/bookings/{id}/cancel` — Cancellation with slot release.
- `POST /api/payments/simulate` — Cash on Service & clearly labeled Simulated UPI only.

## Reviews, Notifications, Complaints & Dashboards
- `POST /api/reviews` (`FARMER`) — One review per completed booking; updates average rating.
- `GET /api/owner/reviews` (`OWNER`) — Reviews across owner's machinery.
- `GET /api/notifications`, `PATCH /api/notifications/{id}/read`, `POST /api/notifications/read-all`.
- `POST /api/complaints`, `GET /api/complaints`.
- `GET /api/farmer/dashboard`, `GET /api/owner/dashboard`, `GET /api/admin/dashboard`.

## Admin Operations (`ROLE_ADMIN`)
- `GET /api/admin/users?role=`
- `PATCH /api/admin/users/{id}/status` — Suspend / reactivate user account.
- `PATCH /api/admin/owners/{userId}/verify` — Approve / reject owner verification.
- `GET /api/admin/machinery/pending`
- `PATCH /api/admin/machinery/{id}/approval`
- `POST /api/admin/categories`, `PUT /api/admin/categories/{id}`
- `POST /api/admin/locations/import` — Upload official AP CSV dataset (`district_name,district_code,mandal_name,village_name,pincode,latitude,longitude`).
- `PATCH /api/admin/complaints/{id}/resolve`
- `GET /api/admin/audit-logs`
