# ISH Benefits Management System — Sprint & Module Progress Tracker

**Last Updated:** 2026-12-06  
**Active Branch:** `main`  
**Remote:** `https://github.com/pramod-kumar-sahu/ISH_Project.git`

---

## 1. Completed Milestones

| Milestone / Module | Status | Verified Checks | Commit ID |
| :--- | :--- | :--- | :--- |
| **Sprint 0 — Foundation & Tooling** | **COMPLETE** | `mvnw clean test` (`7/7` H2/JUnit5), `ng build`, `ng test` (`3/3` Karma ChromeHeadless) | `2946980` |
| **Sprint 1A — `ish-common-security` & `auth-user-service`** *(Modules 1, 2, 31, 32)* | **COMPLETE (H2 Verified)** | `mvnw clean test` (`23/23` across `ish-common-security` `3/3` + `auth-user-service` `20/20`) | `4ef5f94` |
| **Sprint 1B — `api-gateway`** *(Port 8080)* | **COMPLETE (Verified)** | `mvnw clean test` (`26/26` total backend tests including `ApiGatewayRoutingAndSecurityTest` `3/3`) | `1a331c1` |
| **Sprint 1C — `ish-frontend` Auth & Admin UI + Live Gateway E2E** | **COMPLETE (H2 + Live E2E Verified)** | `ng build` succeeded; `ng test` (`7/7` Karma specs); Live HTTP E2E across `api-gateway` (`18080`) + `auth-user-service` (`18081`) passed (`12/12` assertions) | `65f5dd8` |
| **Sprint 2 — `application-intake-service` & Angular Intake Wizard** *(Modules 3, 4, 14, 17, 21)* | **COMPLETE (H2 + 3-Service Live E2E Verified)** | `mvnw clean test` (`32/32` across 7 modules); `ng build` & `ng test` (`9/9` Karma specs); Live 3-service E2E via Gateway passed (`5/5` probes) | `ca71502` |
| **Sprint 3 — `verification-integration-service` & Angular Verification Workbench** *(Modules 15, 16, 18, 19)* | **COMPLETE (H2 + 3-Service Live E2E Verified)** | `mvnw clean test` (`39/39` across 8 modules); `ng build` & `ng test` (`10/10` Karma specs); Live 3-service E2E via Gateway passed (`6/6` probes) | *Committed in next step* |

---

## 2. Sprint 3 Completion & Next Planned Sprint

- **Sprint 3 (Modules 15, 16, 18, 19 — `verification-integration-service`):** **COMPLETE** under H2/in-memory verification (`verification-integration-service` on port `8083`, Flyway `V1`, synthetic SSA identity / Wage Clearinghouse / Asset Registry adapters wrapped with Resilience4j `@Retry` and `@CircuitBreaker`, discrepancy percentage scoring, supervisor override, masked SSN handling, transactional `outbox_events` for `ish.verif.verification.completed.v1`, Gateway routing, and Angular Verification Workbench `/verifications`).
- **Sprint 4 (Modules 5, 20, 23 — `eligibility-rules-service`):** *Next eligible sprint.* 2026 FPL guideline administration, rule configuration registry, deterministic MEDICAID (138% FPL), SNAP (130% gross / 100% net + Thrifty Food Plan), and TANF rules engine + simulation mode, transactional outbox (`ish.rules.eligibility.determined.v1`), Gateway routing, and Angular Eligibility & Rules Workbench UI.
- **Pending Local MySQL Check:** All Sprint 1–3 Flyway migrations (`auth-user-service` `V1`–`V3`, `application-intake-service` `V1`, `verification-integration-service` `V1`) are ready; local MySQL 8.0.46 execution remains pending user `.env` / DB credential setup.

---

## 3. Pending Local MySQL & Infrastructure-Dependent Tasks

> These items are explicitly tracked as **pending** and have **NOT** been marked as passed until the required local credentials/infrastructure are configured and executed:

- [ ] **Local MySQL 8.0.46 Provisioning & `.env` Configuration:** Create `ish_*_db` schemas, `ish_migrator` & `ish_app` accounts, and `C:\ISH PROJECT\.env` (`ISH_DB_PASSWORD`, `ISH_FLYWAY_PASSWORD`, `ISH_ENCRYPTION_SECRET`, `ISH_JWT_SECRET`).
- [ ] **Flyway Migration Execution on Local MySQL (`ish_auth_db`):** Execute `auth-user-service` under `local` profile to run and verify `V1__init_auth_schema.sql`, `V2__seed_reference_roles.sql`, and `V3__seed_rbac_permissions_matrix.sql`, confirm `flyway_schema_history`, verify `ddl-auto: validate`, and verify least-privilege `ish_app` DML permissions.
- [ ] **Docker Compose & Testcontainers Integration Suite:** Pending Docker Desktop installation (Redis 7.2 `RedisTokenRevocationStore` integration test, Kafka 3.7 KRaft `ish.audit.security.event.v1` delivery test, and MySQL 8.0 Testcontainers suite).
