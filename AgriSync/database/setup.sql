-- AgriSync MySQL 8.0+ database setup script
-- Run as a privileged MySQL user before starting the Spring Boot backend:
--   mysql -u root -p < database/setup.sql

CREATE DATABASE IF NOT EXISTS agrisync_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- Optional dedicated least-privilege application account (replace placeholder password before use):
-- CREATE USER IF NOT EXISTS 'agrisync_app'@'localhost' IDENTIFIED BY 'CHANGE_ME_STRONG_PASSWORD';
-- GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES, DROP
--   ON agrisync_db.* TO 'agrisync_app'@'localhost';
-- FLUSH PRIVILEGES;

-- Schema creation and reference seeding are managed strictly by Flyway migrations
-- inside agrisync-backend/src/main/resources/db/migration/
-- Hibernate runs with spring.jpa.hibernate.ddl-auto=validate and never deletes data on startup.
