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
| **Sprint 1B — `api-gateway`** *(Port 8080)* | **COMPLETE (Mock Downstream Verified)** | `mvnw clean test` (`26/26` total backend tests including `ApiGatewayRoutingAndSecurityTest` `3/3`) | *Committed in next step* |

---

## 2. Current & Upcoming Sprint 1 Components

1. **`auth-user-service` (Port 8081):** Implemented & H2-verified (`AuthController`, `UserController`, `RoleController`, `AuditController`, `AdminConfigController`, `JwtAuthenticationFilter`, BCrypt-12, 5-attempt 423 lockout, refresh rotation, logout JTI revocation, immutable `audit_logs` with `REQUIRES_NEW` propagation, Flyway `V1`–`V3`).
2. **`api-gateway` (Port 8080):** Implemented & verified (`CorrelationIdGatewayFilter`, `JwtAuthenticationGatewayFilter` with `TokenRevocationStore` check & `X-User-Id` / `X-User-Roles` header propagation, CORS for `http://localhost:4200`, `WebTestClient` integration tests).
3. **`ish-frontend` Auth & Admin UI:** *Next component.* Login, Citizen Registration, `AuthService`, 401 refresh interceptor, Role-guarded Admin User/Role/Audit screens, E2E/integration verification.

---

## 3. Pending Local MySQL & Infrastructure-Dependent Tasks

> These items are explicitly tracked as **pending** and have **NOT** been marked as passed until the required local credentials/infrastructure are configured and executed:

- [ ] **Local MySQL 8.0.46 Provisioning & `.env` Configuration:** Create `ish_*_db` schemas, `ish_migrator` & `ish_app` accounts, and `C:\ISH PROJECT\.env` (`ISH_DB_PASSWORD`, `ISH_FLYWAY_PASSWORD`, `ISH_ENCRYPTION_SECRET`, `ISH_JWT_SECRET`).
- [ ] **Flyway Migration Execution on Local MySQL (`ish_auth_db`):** Execute `auth-user-service` under `local` profile to run and verify `V1__init_auth_schema.sql`, `V2__seed_reference_roles.sql`, and `V3__seed_rbac_permissions_matrix.sql`, confirm `flyway_schema_history`, verify `ddl-auto: validate`, and verify least-privilege `ish_app` DML permissions.
- [ ] **Docker Compose & Testcontainers Integration Suite:** Pending Docker Desktop installation (Redis 7.2 `RedisTokenRevocationStore` integration test, Kafka 3.7 KRaft `ish.audit.security.event.v1` delivery test, and MySQL 8.0 Testcontainers suite).
