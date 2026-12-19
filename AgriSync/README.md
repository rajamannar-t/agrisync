# AgriSync

**Modern Farming. Affordable Machinery.**  
*Access the agricultural machinery you need, when you need it, without the burden of ownership.*

AgriSync is a full-stack, location-based individual agricultural machinery rental platform built for small and marginal farmers in Andhra Pradesh, India.

## Environment Note
Java 21, Maven, and MySQL are not installed in the AI Studio browser sandbox. Therefore, the complete, fixed-stack exportable project has been generated under `AgriSync/` for local execution in VS Code. No stack substitution (no Node/Express backend, no PostgreSQL, no Firebase, no TypeScript, no localStorage database) was performed.

## Fixed Tech Stack
- **Frontend (`agrisync-frontend/`)**: React (JavaScript + JSX), Vite, Tailwind CSS v4, React Router DOM, Axios, React Leaflet, Recharts, Lucide React, `react-i18next` (English & Telugu)
- **Backend (`agrisync-backend/`)**: Java 21, Spring Boot 3.4.2, Spring Web, Spring Data JPA, Hibernate (`ddl-auto=validate`), Spring Security + JWT (`jjwt`), Maven, Jakarta Validation, Swagger/OpenAPI (`springdoc`), JUnit 5 & Mockito, Testcontainers MySQL
- **Database (`database/`)**: MySQL 8.0+ (`agrisync_db`), Flyway migrations (`V1__init_schema.sql`, `V2__seed_ap_reference_data.sql`)
- **Maps & Routing**: OpenStreetMap, Leaflet, OSRM or OpenRouteService (configurable via backend env vars) with Haversine pre-filter and explicitly labeled fallback approximation

## Project Structure
```
AgriSync/
├── agrisync-backend/
│   ├── pom.xml
│   ├── mvnw, mvnw.cmd, .mvn/wrapper/
│   ├── .env.example
│   └── src/
│       ├── main/java/com/agrisync/{config,controller,dto,entity,exception,integration,optimization,repository,security,service,util}
│       ├── main/resources/{application.properties,application-dev.properties,db/migration/}
│       └── test/java/com/agrisync/
├── agrisync-frontend/
│   ├── package.json, vite.config.js, index.html, .env.example
│   └── src/{components,context,hooks,layouts,locales,pages,routes,services,utils}
├── database/setup.sql
├── docs/{API.md,ER_DIAGRAM.md,ALGORITHMS.md}
├── .gitignore
└── README.md
```

## Quick Start (Local VS Code)

### 1. Create MySQL Database
```bash
mysql -u root -p < database/setup.sql
```

### 2. Configure & Run Backend (Port 8080)
```bash
cd agrisync-backend
export DB_URL="jdbc:mysql://localhost:3306/agrisync_db?serverTimezone=Asia/Kolkata"
export DB_USERNAME="root"
export DB_PASSWORD="your_mysql_password"
export JWT_SECRET="replace-with-at-least-32-character-random-secret"
export AGRISYNC_ADMIN_EMAIL="admin@agrisync.in"
export AGRISYNC_ADMIN_PASSWORD="StrongAdminPassword@2026"
export AGRISYNC_DEV_SEED_PASSWORD="StrongDevPassword@2026"

mvn clean test
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```
Swagger UI: `http://localhost:8080/swagger-ui.html`

### 3. Configure & Run Frontend (Port 5173)
```bash
cd agrisync-frontend
cp .env.example .env
npm install
npm run dev
```

## Dev Seed Data (`@Profile("dev")` — Idempotent)
Runs only when the `users` table is empty (never deletes existing data):
- **Admin**: `AGRISYNC_ADMIN_EMAIL` / `AGRISYNC_ADMIN_PASSWORD` (default in `application-dev.properties`: `admin@agrisync.in` / `AgriAdmin@2026`)
- **Farmers (15)**: `farmer1@dev.agrisync.in` … `farmer15@dev.agrisync.in` / `AGRISYNC_DEV_SEED_PASSWORD` (default: `AgriDev@2026`)
- **Owners (15)**: `owner1@dev.agrisync.in` … `owner15@dev.agrisync.in` / `AGRISYNC_DEV_SEED_PASSWORD`
- **42 machinery listings** across 12 categories and verified AP towns/villages, plus 6 sample bookings, simulated payments, reviews, notifications, and 1 sample complaint.

## Running MySQL Integration Tests
Requires Docker locally:
```bash
cd agrisync-backend
RUN_MYSQL_IT=true mvn test
```

## Key Safeguards
- BCrypt password hashing, stateless JWT auth, auth endpoint rate limiting, restricted CORS
- `ADMIN` cannot self-register
- `PESSIMISTIC_WRITE` row locking + transactions + idempotency keys prevent concurrent double bookings
- Magic-byte, MIME, size, and path-confinement validation on image uploads
- BigDecimal monetary math and immutable booking price snapshots
- OpenStreetMap routing timeout, cache, and explicit straight-line fallback labeling

## Known Limitations
- Default `V2__seed_ap_reference_data.sql` seeds all **26 AP district headquarters** with verified published coordinates plus 30 major mandals and 35 towns/villages. To load the complete official AP revenue village directory without inventing coordinates, use `POST /api/admin/locations/import` with your official CSV dataset.
- Public OSRM (`router.project-osrm.org`) is rate-limited; configure `OPENROUTESERVICE_API_KEY` or self-host OSRM for production traffic.
- Payments are strictly Cash on Service and Simulated UPI only (no real payment gateway).
- Maven Wrapper jar is downloaded on first run when `mvn` is unavailable.
