# Integrated Social Health (ISH) Benefits Management System
## Document 10: Technical Review, Architecture Audit & Formal Baseline Approval

---

### 1. Document Control & Audit Metadata

- **Review Title:** Comprehensive Technical Review & Enterprise Architecture Audit
- **Reviewers:** Independent Senior Solution Architect, Senior Business Analyst, Lead Technical Reviewer
- **Evaluation Date:** November 2026
- **Review Status:** APPROVED WITH CORRECTIVE ENHANCEMENTS
- **Target Project:** Integrated Social Health (ISH) Benefits Management System

---

### 2. Comprehensive 12-Point Architectural Review & Findings

The review team conducted a rigorous architectural audit across all 12 criteria specified in the review charter:

#### 1. Are all 38 proposed functional areas explained properly?
- **Finding:** **SATISFACTORY.** All 38 modules are documented in [02_BUSINESS_REQUIREMENTS_DOCUMENT.md](file:///C:/ISH%20PROJECT/docs/02_BUSINESS_REQUIREMENTS_DOCUMENT.md) with explicit business purpose, real-world value, user roles, inputs, outputs, core rules, and dependencies.
- **Enhancement Applied:** Clarified statutory nuances, including the SNAP mathematical benefit formula rounding, 10-day notice rules, and passive vs. active renewal cycles.

#### 2. Are any important business functions missing?
- **Finding:** **4 CRITICAL BUSINESS GAPS IDENTIFIED & RESOLVED:**
  1. *Expedited Service Triage (7-Day SNAP Rule):* Real-world welfare mandates that households with near-zero income/assets must receive expedited benefits within 7 calendar days. Added to Module 3 (Intake) and Module 12 (Tasks).
  2. *Master Person Index (MPI) / Golden Citizen Record:* Prevents client fragmentation across multiple cases or household variations. Integrated into Module 3 & Module 17.
  3. *Authorized Representative Management:* Essential for institutionalized, disabled, or elderly citizens. Added to Module 3 and RBAC matrix.
  4. *Advance Adverse Action Notice Period (10-Day Rule):* Mandated by constitutional due process before reducing or terminating benefits. Integrated into Module 6 (Notices) and Module 30 (Appeals).

#### 3. Are module dependencies correct?
- **Finding:** **CORRECTED.** The initial dependency graph deferred Document/Notice capabilities too late in the cycle. Intake requires immediate submission receipts and verification checklists. Document & Notification dispatch interfaces have been decoupled into core shared contracts so receipt dispatches function in early sprints.

#### 4. Are the microservice boundaries appropriate?
- **Finding:** **SATISFACTORY & OPTIMIZED.** Grouping 38 areas into 8 microservices based on DDD Bounded Contexts avoids both the unmanageable operational overhead of 38 services and the tight coupling of a monolith.
- **Enhancement Applied:** Introduced shared Maven modules (`ish-common-dto`, `ish-common-security`, `ish-common-events`) managed by the parent POM (`ish-backend/pom.xml`) to eliminate duplicated DTOs and security utilities across services.

#### 5. Is the database design scalable and consistent?
- **Finding:** **3 CRITICAL DATABASE INCONSISTENCIES IDENTIFIED & CORRECTED:**
  1. *Blind Indexing Missing:* Added `primary_applicant_ssn_search_hash` and `member_ssn_search_hash` (Salted SHA-256) to enable $O(1)$ lookups on encrypted SSNs in MySQL.
  2. *Duplicate Payment Risk:* Added unique constraint `uk_issuance_case_prog_month (case_number, program_code, benefit_month_year)` to `benefit_issuances` to guarantee batch idempotency.
  3. *Tasks Table Flexibility:* Refactored `tasks` to support both `APPLICATION` and `CASE` entities so intake triage tasks can be tracked before a formal ongoing case exists.
  4. *Flyway Integration:* Enforced Flyway database migrations across all microservices, forbidding Hibernate auto-ddl in enterprise execution.

#### 6. Are API contracts properly defined?
- **Finding:** **SATISFACTORY.** Endpoints follow REST conventions, RFC 7807 Problem Details error models, Spring Data pagination, and OpenAPI 3.0 annotations.

#### 7. Is the Kafka communication strategy correct?
- **Finding:** **SATISFACTORY & ENHANCED.** 
  - Standard event envelopes (`eventId`, `eventType`, `correlationId`, `timestamp`, `payload`) enforced.
  - Added explicit **Dead Letter Queue (DLQ)** topics (`*.DLQ`) with 3-retry backoffs.
  - Documented isolated consumer group naming per service.

#### 8. Are authentication and authorization properly designed?
- **Finding:** **SATISFACTORY.** Short-lived JWT (15-min) + secure `HttpOnly` refresh cookies (7-day), Redis token revocation blocklist, BCrypt (cost 12), and four-eyes Separation of Duties programmatically enforced.

#### 9. Are frontend and backend responsibilities clearly separated?
- **Finding:** **SATISFACTORY.** The Angular 17+ frontend handles UX, multi-step reactive forms, and client validation. The backend rules engine is 100% authoritative; eligibility calculations never occur on the client.

#### 10. Are the Agile sprints realistic?
- **Finding:** **CORRECTED.** Added **Sprint 0: Engineering Enablement & Foundation Scaffolding** before Sprint 1 to isolate repository creation, shared libraries, and Docker Compose setup, preventing churn in Sprint 1.

#### 11. Are testing and deployment strategies complete?
- **Finding:** **SATISFACTORY.** Comprehensive pyramid: Unit testing (JUnit 5 + Mockito), Integration testing with real MySQL/Kafka containers (Testcontainers), and API contract testing. Strict rule maintained: no test is ever reported passed unless executed in terminal.

#### 12. Are there any unnecessary technologies or architectural complications?
- **Finding:** **STREAMLINED & SIMPLIFIED:**
  1. *MongoDB Removed:* Confirmed MySQL 8.0 native `JSON` columns fulfill all dynamic schema needs with zero cross-database transaction overhead.
  2. *ZooKeeper Removed:* Kafka 3.x configured in modern **KRaft mode**, saving memory and container complexity.
  3. *Eureka Discovery Server Removed:* Inter-service routing handled cleanly via **Docker Compose internal DNS** and Spring Cloud Gateway routes, eliminating discovery server overhead.

---

### 3. Final Approved Architecture Proposal

```mermaid
graph TD
    Client["Angular 17+ Client App\n(Citizen Portal, Caseworker UI, Supervisor Console)"]
    Gateway["Spring Cloud API Gateway (Port 8080)\n[JWT Validation, Rate Limiting, Route Forwarding, Correlation ID]"]

    subgraph ServiceMesh ["Core ISH Microservices Mesh (Java 17 / Spring Boot 3.x)"]
        S1["auth-user-service (Port 8081)\n[Admin, User Mgmt, RBAC, Security Audit]"]
        S2["application-intake-service (Port 8082)\n[Intake, Household, Duplicates, Change Reports, Support]"]
        S3["verification-integration-service (Port 8083)\n[Identity SSA, Wage Hub, Asset Registry, External Gateway]"]
        S4["eligibility-rules-service (Port 8084)\n[Rules Engine, FPL Thresholds, Benefit Calculation]"]
        S5["case-management-service (Port 8085)\n[Case Master, Tasks, Appointments, Renewals, Appeals, QA]"]
        S6["benefit-payment-service (Port 8086)\n[Issuance, EBT Ledger, Direct Deposit, Adjustments, Recovery]"]
        S7["document-correspondence-service (Port 8087)\n[Document Vault, Notice Generation, Multi-Channel SMS/Email]"]
        S8["reporting-analytics-service (Port 8088)\n[Reports, Dashboards, Compliance, Archival]"]
    end

    Kafka["Apache Kafka 3.x (KRaft Mode - Port 9092)\n(Event Choreography, Sagas, DLQs)"]
    Redis["Redis 7.x In-Memory Cache (Port 6379)\n(FPL Rules, Token Revocation, Metric Caches)"]
    DB[("MySQL 8.0 Databases (Port 3306)\n(8 Dedicated Schemas + Flyway Migrations)")]

    Client --> Gateway
    Gateway --> ServiceMesh
    ServiceMesh <--> Kafka
    ServiceMesh <--> Redis
    ServiceMesh <--> DB
```

---

### 4. Final Module Development Sequence

```mermaid
flowchart TD
    S0["Sprint 0:\nEngineering Enablement & Shared Libs\n[Parent POM, Common DTOs, Docker KRaft, Angular Shell]"]
    S1["Sprint 1:\nSecurity, Auth & Administration\n[Modules: 1, 2, 31, 32]"]
    S2["Sprint 2:\nApplication Intake & Citizen Portal\n[Modules: 3, 4, 14, 17, 21]"]
    S3["Sprint 3:\nVerification & Integration Gateway\n[Modules: 15, 16, 18, 19]"]
    S4["Sprint 4:\nPolicy Configuration & Eligibility Engine\n[Modules: 5, 20, 23]"]
    S5["Sprint 5:\nCase Management & Workflows\n[Modules: 9, 11, 12, 34]"]
    S6["Sprint 6:\nBenefit Issuance & Payment Ledgers\n[Modules: 7, 24, 25, 28]"]
    S7["Sprint 7:\nDocuments & Multi-Channel Communications\n[Modules: 6, 10, 29]"]
    S8["Sprint 8:\nLifecycle Changes & Recovery\n[Modules: 13, 22, 26, 27]"]
    S9["Sprint 9:\nAppeals, Quality Assurance & Compliance\n[Modules: 30, 33, 35, 38]"]
    S10["Sprint 10:\nAnalytics, Archival & System Hardening\n[Modules: 8, 36, 37]"]

    S0 --> S1 --> S2 --> S3 --> S4 --> S5 --> S6 --> S7 --> S8 --> S9 --> S10
```

---

### 5. Module Dependency Matrix

The following matrix documents upstream dependencies for every functional module:

| Module Number & Name | Direct Prerequisite Modules | Upstream Microservice Dependencies |
| :--- | :--- | :--- |
| **1. Administration** | Sprint 0 Shared Libs | None |
| **2. User Management** | 1, 32 | `auth-user-service` |
| **3. Application Registration** | 2, 21 | `auth-user-service` |
| **4. Data Collection** | 3, 17 | `application-intake-service` |
| **5. Eligibility Determination** | 4, 15, 16, 18, 20 | `application-intake-service`, `verification-integration-service` |
| **6. Correspondence Management** | 5, 10 | `document-correspondence-service`, `eligibility-rules-service` |
| **7. Benefit Issuance** | 5, 23 | `eligibility-rules-service`, `case-management-service` |
| **8. Reports** | 9, 25, 31 | `case-management-service`, `benefit-payment-service` |
| **9. Case Management** | 3, 5 | `application-intake-service`, `eligibility-rules-service` |
| **10. Document Management** | 3, 9 | `document-correspondence-service` |
| **11. Appointment Management** | 9, 12 | `case-management-service` |
| **12. Task and Workload Management**| 2, 9 | `auth-user-service`, `case-management-service` |
| **13. Renewal and Recertification**| 5, 9, 22 | `case-management-service`, `eligibility-rules-service` |
| **14. Application Status Tracking**| 3, 9 | `application-intake-service` |
| **15. Identity Verification** | 3, 19 | `application-intake-service`, `verification-integration-service` |
| **16. Income Verification** | 4, 19 | `application-intake-service`, `verification-integration-service` |
| **17. Household Management** | 3, 4 | `application-intake-service` |
| **18. Asset Verification** | 4, 19 | `application-intake-service`, `verification-integration-service` |
| **19. External Data Integration** | Sprint 0 Shared Libs | Outbound synthetic mock endpoints |
| **20. Rules Configuration** | 1 | `auth-user-service` |
| **21. Duplicate Application Detection**| 3 | `application-intake-service` |
| **22. Change Reporting** | 9, 17 | `case-management-service`, `application-intake-service` |
| **23. Benefit Calculation** | 5, 20 | `eligibility-rules-service` |
| **24. Electronic Benefit Transfer (EBT)**| 7, 25 | `benefit-payment-service` |
| **25. Payment Management** | 7 | `benefit-payment-service` |
| **26. Benefit Adjustment** | 25, 34 | `benefit-payment-service`, `case-management-service` |
| **27. Benefit Recovery** | 25, 26 | `benefit-payment-service` |
| **28. Payment Reconciliation** | 24, 25 | `benefit-payment-service` |
| **29. Notification Management** | 2, 6 | `auth-user-service`, `document-correspondence-service` |
| **30. Appeals and Grievances** | 6, 9, 34 | `case-management-service`, `document-correspondence-service` |
| **31. Audit Trail Management** | Sprint 0 Shared Libs | Universal across all services |
| **32. Role-Based Access Control**| 2 | `auth-user-service` |
| **33. Quality Assurance** | 5, 9, 23 | `case-management-service`, `eligibility-rules-service` |
| **34. Supervisor Approval** | 9, 12, 23 | `case-management-service` |
| **35. Compliance Management** | 6, 9 | `case-management-service`, `document-correspondence-service` |
| **36. Data Archival** | 9, 25, 31 | `reporting-analytics-service` |
| **37. Dashboard and Analytics** | 8, 9, 25 | `reporting-analytics-service` |
| **38. Customer Support** | 2, 9 | `auth-user-service`, `case-management-service` |

---

### 6. Sprint 0 Detailed Backlog (Platform Inception & Engineering Enablement)

- **User Story 0.1: Maven Multi-Module Hierarchy:**  
  *As an engineer, I want a root Maven parent POM declaring dependency management for Spring Boot 3.2+, Spring Cloud 2023.x, Testcontainers, and Lombok, so that all microservices inherit identical dependency versions.*
- **User Story 0.2: Shared Core Modules:**  
  *As an engineer, I want `ish-common-dto`, `ish-common-security`, and `ish-common-events` reusable libraries, so that common exception models (RFC 7807), JWT decoders, and Kafka event envelopes are maintained in a single place.*
- **User Story 0.3: Local Docker Compose Topology:**  
  *As a developer, I want a single `docker-compose.yml` file configuring MySQL 8.0 (with 8 schema initialization scripts), Redis 7.x, and Apache Kafka 3.x (KRaft mode), so that the entire infrastructure stack spins up with one command.*
- **User Story 0.4: Database Migration Foundation (Flyway):**  
  *As a database architect, I want Flyway integrated into all service templates, so that database migrations run automatically on startup.*
- **User Story 0.5: Angular 17+ Shell Workspace:**  
  *As a frontend developer, I want an initialized Angular 17+ standalone workspace with Tailwind CSS, base routing layouts, and an HTTP interceptor skeleton.*

---

### 7. Initial Repository Directory Structure

```text
C:\ISH PROJECT/
├── docs/                                   # Complete architecture & specifications (10 docs + README)
├── docker/                                 # Infrastructure as Code
│   ├── docker-compose.yml                  # MySQL 8, Redis 7, Kafka 3 (KRaft)
│   └── mysql/
│       └── init/
│           └── 01-init-databases.sql       # Creates all 8 dedicated schemas & service users
├── ish-backend/                            # Maven multi-module parent project
│   ├── pom.xml                             # Parent POM (BOM, plugin management, Java 17)
│   ├── ish-common/                         # Shared internal libraries
│   │   ├── ish-common-dto/                 # Standard Error models, Pagination, Audit DTOs
│   │   ├── ish-common-security/            # JWT validator, AES encryption converter, RBAC helpers
│   │   └── ish-common-events/              # Kafka Event Envelope, Correlation ID interceptors
│   ├── api-gateway/                        # Spring Cloud Gateway (Port 8080)
│   ├── auth-user-service/                  # Identity, RBAC, Admin, Audit (Port 8081)
│   ├── application-intake-service/         # Intake, Household, Duplicates (Port 8082)
│   ├── verification-integration-service/   # Identity SSA, Wage Hub, Asset Registry (Port 8083)
│   ├── eligibility-rules-service/          # Rules Engine, FPL Config, Calculation (Port 8084)
│   ├── case-management-service/            # Master Cases, Tasks, Appointments (Port 8085)
│   ├── benefit-payment-service/            # Issuance, EBT Ledger, Payments (Port 8086)
│   ├── document-correspondence-service/    # Documents, Notices, Notifications (Port 8087)
│   └── reporting-analytics-service/        # Reports, Dashboards, Archival (Port 8088)
└── ish-frontend/                           # Angular 17+ Standalone Single Page Application
    ├── package.json
    ├── angular.json
    ├── tailwind.config.js
    └── src/
        ├── app/
        │   ├── core/                       # Interceptors, Guards, Auth Service
        │   ├── shared/                     # UI Primitives, Pipes, Directives
        │   ├── layouts/                    # Citizen, Caseworker, Auth shells
        │   └── features/                   # Lazy-loaded feature routes
        └── assets/                         # Static images, icons, synthetic templates
```

---

### 8. Development Environment Setup Requirements

To develop, execute, and test the platform, the workstation requires:

| Tool / Runtime | Minimum Version | Verification Command | Purpose |
| :--- | :--- | :--- | :--- |
| **Java JDK** | 17 LTS (OpenJDK/Temurin) | `java -version` | Core backend runtime. |
| **Apache Maven** | 3.9+ | `mvn -version` | Backend dependency management and build tool. |
| **Node.js** | 20.x LTS | `node -v` | Angular CLI and frontend build toolchain. |
| **Angular CLI** | 17.x+ | `ng version` | Frontend workspace scaffolding and serving. |
| **Docker Desktop** | 24.x+ | `docker --version` | Container runtime for MySQL, Redis, Kafka, and Testcontainers. |
| **Git** | 2.40+ | `git --version` | Source control management. |
| **cURL / Postman** | Latest | `curl --version` | REST API testing and verification. |

#### Resource Allocations:
- Memory: Minimum 16GB RAM recommended. Each Spring Boot microservice is configured with JVM flags `-Xms256m -Xmx512m` in Docker Compose, ensuring the entire 8-service mesh executes cleanly within 4.5GB RAM.

---

### 9. Formal Acceptance Criteria for First Business Module (`auth-user-service`)

Upon starting Sprint 1, `auth-user-service` must satisfy the following strict acceptance criteria before any downstream development is permitted:

#### Gherkin Acceptance Criteria:

```gherkin
Feature: Enterprise Authentication, RBAC and Security Audit Logging

  Scenario: User Login with Valid Credentials Returns Signed JWT and Sets Refresh Cookie
    Given a registered user "caseworker.jane" with password "SecureP@ss2026!" and role "ROLE_CASEWORKER"
    When the user sends a POST request to "/api/v1/auth/login" with valid credentials
    Then the response status code is 200 OK
    And the response body contains a JWT "accessToken" with 15-minute expiration
    And the JWT payload contains claim "sub", "email", and authorities ["ROLE_CASEWORKER", "APP_READ", "TASK_WORK"]
    And the response includes an HttpOnly, Secure cookie "refreshToken" with 7-day expiration
    And an immutable record is appended to the "audit_logs" table with action "USER_LOGIN_SUCCESS"

  Scenario: Account Lockout After 5 Consecutive Failed Attempts
    Given a registered user "supervisor.mark"
    When the user submits an incorrect password 5 consecutive times to "/api/v1/auth/login"
    Then the 5th attempt returns HTTP 423 Locked with error detail "Account locked for 30 minutes due to excessive failed attempts"
    And subsequent login attempts with the correct password are rejected until the lockout window expires

  Scenario: Instant Token Revocation (Logout) via Redis Blocklist
    Given an authenticated user with a valid access token possessing JTI "token-uuid-9901"
    When the user sends a POST request to "/api/v1/auth/logout" with the Bearer token
    Then the response status code is 204 No Content
    And the token JTI is stored in Redis under "ish:auth:revoked:token-uuid-9901" with TTL matching remaining token lifespan
    And any subsequent API request to the API Gateway presenting this token is immediately rejected with HTTP 401 Unauthorized

  Scenario: Mandatory Audit Trail Logging for Sensitive Administrative Actions
    Given an authenticated administrator with "ROLE_SYS_ADMIN"
    When the administrator updates the roles of user "worker.bob" to include "ROLE_SUPERVISOR" via PUT "/api/v1/users/{id}/roles"
    Then the response status code is 200 OK
    And an immutable audit entry is written to "audit_logs" recording actor ID, previous roles, new roles, and correlation ID
```

#### Quality Gates for First Module:
- **Unit Tests:** `JUnit 5` test suite achieving $> 85\%$ line coverage across controllers, services, and security filters.
- **Integration Tests:** `Testcontainers` test validating real MySQL 8.0 schema migration (Flyway) and real Redis token blocklist insertion.
- **Zero Mock Passing:** All test results verified by actual terminal test suite runs.
