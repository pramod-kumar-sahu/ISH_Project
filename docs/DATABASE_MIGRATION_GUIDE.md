# ISH Enterprise Platform — Database & Flyway Migration Guide

**Last Updated:** 2026-12-06  
**Database Engine:** MySQL 8.0 *(H2 `MODE=MYSQL` compatibility verified in CI/automated tests)*  
**Schema Strategy:** Database-per-Service (`8` schemas, `16` versioned Flyway scripts) + strict `spring.jpa.hibernate.ddl-auto=validate`

---

## 1. Database Schemas & Migration Inventory

All 8 transactional microservices own an isolated MySQL schema initialized by [`01-init-databases.sql`](file:///C:/ISH%20PROJECT/docker/mysql/init/01-init-databases.sql):

| # | Microservice (`Port`) | Schema Name | Flyway Migrations |
| :--- | :--- | :--- | :--- |
| 1 | `auth-user-service` (`8081`) | `ish_auth_db` | `V1__init_auth_schema.sql`, `V2__seed_reference_roles.sql`, `V3__seed_rbac_permissions_matrix.sql` |
| 2 | `application-intake-service` (`8082`) | `ish_application_db` | `V1__init_application_intake_schema.sql` |
| 3 | `verification-integration-service` (`8083`) | `ish_verification_db` | `V1__init_verification_schema.sql` |
| 4 | `eligibility-rules-service` (`8084`) | `ish_eligibility_db` | `V1__init_eligibility_schema.sql`, `V2__seed_2026_fpl_and_rules.sql` |
| 5 | `case-management-service` (`8085`) | `ish_case_db` | `V1__init_case_schema.sql`, `V2__add_lifecycle_changes_and_recertifications.sql`, `V3__add_appeals_qa_compliance_support.sql` |
| 6 | `benefit-payment-service` (`8086`) | `ish_payment_db` | `V1__init_payment_schema.sql`, `V2__add_overpayment_claims.sql` |
| 7 | `document-correspondence-service` (`8087`) | `ish_document_db` | `V1__init_document_schema.sql` |
| 8 | `reporting-analytics-service` (`8088`) | `ish_analytics_db` | `V1__init_analytics_schema.sql`, `V2__seed_baseline_kpi_snapshots.sql`, `V3__add_processed_events_table.sql` |

---

## 2. Least-Privilege Account Separation

[`02-grant-service-user.sh`](file:///C:/ISH%20PROJECT/docker/mysql/init/02-grant-service-user.sh) and `application-local.yml` / `application-docker.yml` separate migration and application roles:
- **`ish_migrator` (`spring.flyway.user=${ISH_FLYWAY_USER}`):** Holds DDL + DML privileges to create/alter tables and maintain `flyway_schema_history`.
- **`ish_app` (`spring.datasource.username=${ISH_DB_USER}`):** Holds runtime DML only (`SELECT, INSERT, UPDATE, DELETE`) with zero `DROP`/`ALTER`/`CREATE` permissions.
- **Root Prohibition:** The MySQL `root` account is never referenced in any Spring Boot service configuration.

---

## 3. Verified Schema Alignment & Fixes Applied

Every DB-backed service validates its Flyway DDL scripts against Hibernate entity annotations (`ddl-auto: validate`) via dedicated `FlywaySchemaValidationTest` integration tests:
- **Resolved `@Lob` / `LONGTEXT` Mismatch:** Fixed `OutboxEvent.payload` in `eligibility-rules-service`, `case-management-service`, `benefit-payment-service`, and `document-correspondence-service` by removing `@Lob` while preserving `columnDefinition = "LONGTEXT"`. Previously `@Lob` expected `Types#CLOB` instead of `LONGTEXT`/`LONGVARCHAR`, causing `SchemaManagementException` during `ddl-auto: validate`.
- **Resolved Circular Flyway Initialization in `auth-user-service`:** Fixed `spring.jpa.defer-datasource-initialization` conflict when running `Flyway.migrate()` with Hibernate validation.
- **Idempotency Consumers (`reporting-analytics-service` `V3`):** Added `processed_events` (`V3__add_processed_events_table.sql`) for broker-level deduplication of all 6 ISH Kafka topics.

---

## 4. Verification Status & Native MySQL Execution Commands

### Current Verification Coverage
- **Verified (`8/8` DB services):** All 8 `FlywaySchemaValidationTest` classes ran `flyway.migrate()`, `flyway.validate()`, and Hibernate `ddl-auto: validate` cleanly under H2 `MODE=MYSQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE` during `.\mvnw.cmd clean verify`.
- **Blocked on Local Host:** Native execution against `MySQL 8.0.46` (`127.0.0.1:3306`) and `MySqlAndRedisContainerTest` / `KafkaAndMySqlContainerTest` did not execute because `.env` DB credentials and Docker Desktop/WSL2 are absent.

### Executing Migrations Against Local MySQL 8.0
Once schemas and `.env` credentials are configured:
```powershell
# Run Flyway + Hibernate schema validation cleanly by starting a service with the local profile:
.\mvnw.cmd -pl auth-user-service spring-boot:run -Dspring-boot.run.profiles=local
```
Inspect applied history inside MySQL:
```sql
SELECT installed_rank, version, description, type, script, checksum, success
FROM ish_auth_db.flyway_schema_history
ORDER BY installed_rank;
```
Or inspect Flyway directly via Maven plugin (without storing passwords in shell history; read from environment variables):
```powershell
.\mvnw.cmd -pl auth-user-service flyway:info "-Dflyway.url=jdbc:mysql://localhost:3306/ish_auth_db" "-Dflyway.user=$env:ISH_FLYWAY_USER" "-Dflyway.password=$env:ISH_FLYWAY_PASSWORD"
```
