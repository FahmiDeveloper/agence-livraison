-- Standalone PostgreSQL script for manual database creation / pgAdmin inspection.
-- Spring Boot Flyway automatically executes:
--   backend/src/main/resources/db/migration/V1__init_schema.sql  (schéma, 10 tables)
--   backend/src/main/resources/db/migration/V2__seed_data.sql    (données de démonstration)

CREATE DATABASE colisflow_db;
