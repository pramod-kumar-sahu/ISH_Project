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
| **Sprint 3 — `verification-integration-service` & Angular Verification Workbench** *(Modules 15, 16, 18, 19)* | **COMPLETE (H2 + 3-Service Live E2E Verified)** | `mvnw clean test` (`39/39` across 8 modules); `ng build` & `ng test` (`10/10` Karma specs); Live 3-service E2E via Gateway passed (`6/6` probes) | `140ecda` |
| **Sprint 4 — `eligibility-rules-service` & Angular Eligibility Workbench** *(Modules 5, 20, 23)* | **COMPLETE (H2 + 3-Service Live E2E Verified)** | `mvnw clean install` (`46/46` across 9 modules); `ng build` & `ng test` (`12/12` Karma specs); Live 3-service E2E via Gateway passed (`7/7` checks) | `5207d85` |
| **Sprint 5 — `case-management-service` & Angular Case Workbench** *(Modules 6, 9, 10, 22, 24)* | **COMPLETE (H2 + 3-Service Live E2E Verified)** | `mvnw clean install` (`49/49` across 10 modules); `ng build` & `ng test` (`14/14` Karma specs); Live 3-service E2E via Gateway passed (`6/6` checks) | `89f2c4f` |
| **Sprint 6 — `benefit-payment-service` & Angular EBT Ledger** *(Modules 7, 8)* | **COMPLETE (H2 + 3-Service Live E2E Verified)** | `mvnw clean install` (`52/52` across 11 modules); `ng build` & `ng test` (`16/16` Karma specs); Live 3-service E2E via Gateway passed (`5/5` checks) | `196d250` |
| **Sprint 7 — `document-correspondence-service` & Angular Document Vault / Inbox** *(Modules 11, 25)* | **COMPLETE (H2 + 3-Service Live E2E Verified)** | `mvnw clean install` (`55/55` across 12 modules); `ng build` & `ng test` (`18/18` Karma specs); Live 3-service E2E via Gateway passed (`4/4` checks) | `0dce344` |
| **Sprint 8 — Change Reporting, Recertifications & Overpayment Recovery** *(Modules 12, 13, 26)* | **COMPLETE (H2 + 4-Service Live E2E Verified)** | `mvnw clean install` (`57/57` across 12 modules); `ng build` & `ng test` (`20/20` Karma specs); Live 4-service E2E via Gateway passed (`3/3` checks) | *Committed in next step* |

---

## 2. Sprint 8 Completion & Next Planned Sprint

- **Sprint 8 (Modules 12, 13, 26 — Change Reporting, Recertifications & Overpayment Recovery):** **COMPLETE** under H2/in-memory verification (`case-management-service` Flyway `V2` for `change_reports` & `recertifications`, `CHANGE_REPORTED` transactional outbox event `ish.case.change.reported.v1`, periodic renewal processing extending certification windows, `benefit-payment-service` Flyway `V2` for `overpayment_claims` with statutory monthly recoupment cap enforced atomically against double-entry `RECOUPMENT_DEBIT` ledger transactions, and Angular Changes & Renewals Workbench `/lifecycle`).
- **Sprint 9 (Modules 27, 28, 29, 30, 33, 34, 35, 36 — Appeals, Fair Hearings, QA Audits & Citizen Support):** *Next eligible sprint.* Citizen Appeals & Hearing Officer dockets, QA Random Audit Sampling & Scoring, Regulatory Compliance holds, Citizen Support Ticketing (`case-management-service`), and Angular Appeals / QA / Support UI.
- **Pending Local MySQL Check:** All Sprint 1–8 Flyway migrations (`auth-user-service` `V1`–`V3`, `application-intake-service` `V1`, `verification-integration-service` `V1`, `eligibility-rules-service` `V1`–`V2`, `case-management-service` `V1`–`V2`, `benefit-payment-service` `V1`–`V2`, `document-correspondence-service` `V1`) are ready; local MySQL 8.0.46 execution remains pending user `.env` / DB credential setup.

---

## 3. Pending Local MySQL & Infrastructure-Dependent Tasks

> These items are explicitly tracked as **pending** and have **NOT** been marked as passed until the required local credentials/infrastructure are configured and executed:

- [ ] **Local MySQL 8.0.46 Provisioning & `.env` Configuration:** Create `ish_*_db` schemas, `ish_migrator` & `ish_app` accounts, and `C:\ISH PROJECT\.env` (`ISH_DB_PASSWORD`, `ISH_FLYWAY_PASSWORD`, `ISH_ENCRYPTION_SECRET`, `ISH_JWT_SECRET`).
- [ ] **Flyway Migration Execution on Local MySQL (`ish_auth_db`):** Execute `auth-user-service` under `local` profile to run and verify `V1__init_auth_schema.sql`, `V2__seed_reference_roles.sql`, and `V3__seed_rbac_permissions_matrix.sql`, confirm `flyway_schema_history`, verify `ddl-auto: validate`, and verify least-privilege `ish_app` DML permissions.
- [ ] **Docker Compose & Testcontainers Integration Suite:** Pending Docker Desktop installation (Redis 7.2 `RedisTokenRevocationStore` integration test, Kafka 3.7 KRaft `ish.audit.security.event.v1` delivery test, and MySQL 8.0 Testcontainers suite).
