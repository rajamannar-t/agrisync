# AgriSync — Entity Relationship Overview (17 MySQL Tables)

All tables use `InnoDB`, `utf8mb4_unicode_ci`, primary keys, foreign keys, explicit unique constraints, indexes, timestamps, decimal money columns, and `CHECK` constraints. Schema migrations are managed exclusively by Flyway (`V1__init_schema.sql`, `V2__seed_ap_reference_data.sql`). Hibernate runs with `ddl-auto=validate`.

```mermaid
erDiagram
    users ||--o| farmer_profiles : has
    users ||--o| owner_profiles : has
    districts ||--o{ mandals : contains
    mandals ||--o{ villages : contains
    machinery_categories ||--o{ category_activity_mappings : maps
    agricultural_activities ||--o{ category_activity_mappings : mapped_by
    users ||--o{ machinery : owns
    machinery_categories ||--o{ machinery : classifies
    districts ||--o{ machinery : locates
    mandals ||--o{ machinery : locates
    villages ||--o{ machinery : locates
    machinery ||--o{ availability_slots : blocks
    users ||--o{ bookings : books_as_farmer
    users ||--o{ bookings : receives_as_owner
    machinery ||--o{ bookings : rented_in
    bookings ||--o| payments : paid_by
    bookings ||--o| reviews : reviewed_by
    bookings ||--o{ availability_slots : locks
    users ||--o{ notifications : receives
    users ||--o{ complaints : reports
    users ||--o{ audit_logs : triggers
```
