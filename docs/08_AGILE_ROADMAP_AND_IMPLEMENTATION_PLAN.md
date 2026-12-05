# Integrated Social Health (ISH) Benefits Management System
## Document 08: Agile Roadmap, Sprint Backlog & Implementation Sequence

---

### 1. Phased Implementation Sequence & Dependency Rationale

In complex enterprise platforms, developing all modules simultaneously causes architectural drift and integration gridlock. The ISH platform follows a strict **dependency-driven, phased implementation sequence**:

```mermaid
flowchart TD
    Phase1["Phase 1: Foundation & Security\n[Auth, RBAC, Admin, Audit]\nModules: 1, 2, 31, 32"]
    Phase2["Phase 2: Intake & Citizen Portal\n[Registration, Data Collection, Household, Duplicates]\nModules: 3, 4, 14, 17, 21"]
    Phase3["Phase 3: Verification & Integration Hub\n[Identity, Income, Asset, External Mock Hubs]\nModules: 15, 16, 18, 19"]
    Phase4["Phase 4: Policy & Rules Engine\n[Rules Config, Eligibility Engine, Benefit Calculation]\nModules: 5, 20, 23"]
    Phase5["Phase 5: Case Operations & Workflow\n[Master Cases, Tasks, Appointments, Supervisor Sign-off]\nModules: 9, 11, 12, 34"]
    Phase6["Phase 6: Financial Disbursements & Ledgers\n[Issuance, EBT Ledger, Direct Deposit, Reconciliation]\nModules: 7, 24, 25, 28"]
    Phase7["Phase 7: Documents & Communications\n[Document Vault, Notice Generation, Notifications]\nModules: 6, 10, 29"]
    Phase8["Phase 8: Lifecycle Management\n[Renewals, Change Reports, Adjustments, Recovery]\nModules: 13, 22, 26, 27"]
    Phase9["Phase 9: Governance & Due Process\n[Appeals, Quality Assurance, Compliance, Support]\nModules: 30, 33, 35, 38"]
    Phase10["Phase 10: Analytics & Enterprise Hardening\n[Reports, Dashboards, Archival, End-to-End Stress]\nModules: 8, 36, 37"]

    Phase1 --> Phase2
    Phase2 --> Phase3
    Phase3 --> Phase4
    Phase4 --> Phase5
    Phase5 --> Phase6
    Phase5 --> Phase7
    Phase6 --> Phase8
    Phase5 --> Phase9
    Phase6 --> Phase10
```

#### Why This Sequence is Mandatory:
1. **Security & Identity First (Phase 1):** Without JWT authentication and RBAC roles, subsequent endpoints cannot enforce authorization or attach secure actor IDs to audit trails.
2. **Intake Precedes Verification (Phases 2 & 3):** Verification services require structured household rosters and declared SSNs/incomes to query against external clearinghouses.
3. **Verification Feeds Eligibility (Phases 3 & 4):** The deterministic rules engine cannot evaluate program qualification without verified household numbers and countable assets.
4. **Eligibility Drives Case Management (Phases 4 & 5):** A master case record is only certified once an eligibility outcome is officially determined.
5. **Certification Unlocks Disbursements (Phases 5 & 6):** Financial issuances and EBT credits cannot occur without an approved, certified case record.

---

### 2. Comprehensive Agile Backlog (Sprint 0 through Sprint 10)

Each sprint represents a 2-week development cycle with clear sprint goals, user stories, acceptance criteria, development tasks, testing tasks, and concrete deliverables.

---

#### Sprint 0: Engineering Enablement, Shared Libraries & Infrastructure Foundation
- **Focus Area:** Platform Inception, Build Pipelines & Local Orchestration.
- **Sprint Goal:** Establish the Maven multi-module structure, core shared libraries, Docker Compose infrastructure (MySQL, Redis, Kafka KRaft), Flyway baseline, and the Angular 17+ frontend project shell.
- **Key User Story:**
  - *As a Platform Engineer, I want a standardized Maven multi-module parent project and containerized infrastructure, so that all developers can run all services with automated database migrations and zero manual setup drift.*
- **Acceptance Criteria (Gherkin):**
  ```gherkin
  Scenario: Docker Compose Spins Up All Required Infrastructure
    When the developer executes "docker-compose up -d"
    Then MySQL 8.0 starts and creates schemas for all 8 microservices
    And Redis 7.x starts and responds to PING on port 6379
    And Apache Kafka 3.x starts in KRaft mode on port 9092 without ZooKeeper errors
    And all container health checks report healthy within 60 seconds
  ```
- **Development Tasks:**
  - Create parent `pom.xml` managing Java 17, Spring Boot 3.2+, and Spring Cloud dependencies.
  - Create `ish-common-dto`, `ish-common-security`, and `ish-common-events` reusable libraries under the root `ish-backend/pom.xml` BOM.
  - Create `ish-common-security` (JWT utility, AES-GCM converter, `SecurityContext` extractor).
  - Create `ish-common-events` (Base Kafka Event Envelope, Correlation ID filter).
  - Create `docker-compose.yml` with health checks, resource limits (`-Xmx512m`), and initialization SQL scripts.
  - Initialize Angular 17+ standalone workspace with Tailwind CSS and base layout components.
- **Testing Tasks:**
  - Setup base Testcontainers configuration class for MySQL and Kafka integration tests.
  - Verify Maven clean install builds entire multi-module project cleanly.
- **Deliverables:** Operational Maven build tree, containerized local development stack, Angular workspace shell.

---

#### Sprint 1: Security Foundation, User Management & RBAC
- **Functional Modules Covered:** **1. Administration**, **2. User Management**, **31. Audit Trail Management**, **32. Role-Based Access Control**.
- **Sprint Goal:** Establish the core infrastructure (Spring Cloud Gateway, MySQL, Redis, Kafka), implement the authentication service with JWT/BCrypt, configure the RBAC engine, and set up the Angular layout shell.
- **Key User Story:**
  - *As a System Administrator, I want to authenticate via JWT and manage agency staff roles, so that unauthorized personnel cannot access confidential applicant data.*
- **Acceptance Criteria (Gherkin):**
  ```gherkin
  Scenario: Successful Staff Authentication with Role Claims
    Given a registered caseworker with username "worker.smith" and password "ValidP@ssw0rd123"
    When the user submits credentials to POST /api/v1/auth/login
    Then the system returns HTTP 200 with a signed JWT access token
    And the token claims contain "ROLE_CASEWORKER" and authorities ["APP_READ", "TASK_WORK"]
    And an immutable audit entry is written to "audit_logs" recording the login event
  ```
- **Development Tasks:**
  - Initialize Maven multi-module project and Spring Boot parent POM.
  - Setup Docker Compose for MySQL 8, Redis 7, and Apache Kafka.
  - Implement `auth-user-service` with Spring Security 6.x filter chain.
  - Build Angular auth feature (login form, token interceptor, auth guard).
- **Testing Tasks:**
  - Unit tests for BCrypt password hashing and JWT token generator (`JUnit 5`).
  - Integration test for login failure lockout using `Testcontainers` (MySQL + Redis).
- **Deliverables:** Working `auth-user-service`, `api-gateway`, secure Angular login screen.

---

#### Sprint 2: Application Registration, Intake Data Collection & Duplicate Detection
- **Functional Modules Covered:** **3. Application Registration**, **4. Data Collection**, **14. Application Status Tracking**, **17. Household Management**, **21. Duplicate Application Detection**.
- **Sprint Goal:** Build the citizen intake portal with multi-step reactive forms, household relationship modeling, duplicate application screening, and Kafka submission event dispatch.
- **Key User Story:**
  - *As an Applicant, I want to complete a multi-step benefit application online and receive an instant reference number, so that my request enters the processing queue without paper delays.*
- **Acceptance Criteria (Gherkin):**
  ```gherkin
  Scenario: Intake Duplicate Detection Blocks Duplicate Active Filing
    Given an existing active application in the database for synthetic SSN "999-12-4455"
    When an applicant attempts to submit a new application for the same SSN and SNAP program
    Then the intake engine returns HTTP 409 Conflict with code "DUPLICATE_APPLICATION_EXISTS"
    And prompts the citizen to track their existing reference number
  ```
- **Deliverables:** `application-intake-service` REST endpoints, Angular multi-step wizard, Kafka event `ish.app.application.submitted.v1`.

---

#### Sprint 3: External Data Integration & Automated Verifications
- **Functional Modules Covered:** **15. Identity Verification**, **16. Income Verification**, **18. Asset Verification**, **19. External Data Integration**.
- **Sprint Goal:** Implement the verification integration hub with synthetic clearinghouse stubs (mock SSA, mock Wage Clearinghouse, mock DMV Asset Registry), Resilience4j circuit breakers, and verification discrepancy scoring.
- **Key User Story:**
  - *As a System Worker, I want to automatically verify citizen-reported wages against state wage records, so that cases with matching income are accelerated without manual paystub reviews.*
- **Deliverables:** `verification-integration-service`, synthetic external mock APIs, Kafka event `ish.verif.verification.completed.v1`.

---

#### Sprint 4: Policy Configuration, Eligibility Determination & Benefit Calculation
- **Functional Modules Covered:** **5. Eligibility Determination**, **20. Rules Configuration**, **23. Benefit Calculation**.
- **Sprint Goal:** Deliver the deterministic rules engine evaluating Medicaid (MAGI), SNAP, and TANF against versioned Federal Poverty Level guidelines, computing net income deductions and exact monthly allotments.
- **Key User Story:**
  - *As a Caseworker, I want the rules engine to automatically compute gross income, standard deductions, and net income against active FPL tables, so that benefit allotments are mathematically accurate.*
- **Deliverables:** `eligibility-rules-service`, Redis-cached FPL tables, simulation API, Kafka event `ish.rules.eligibility.determined.v1`.

---

#### Sprint 5: Master Case Management, Workload Tasks & Appointments
- **Functional Modules Covered:** **9. Case Management**, **11. Appointment Management**, **12. Task & Workload Management**, **34. Supervisor Approval**.
- **Sprint Goal:** Implement the core case management service, maintaining permanent case lifecycles, automated task routing, interview appointment booking, and dual-approval workflows for high-dollar cases.
- **Deliverables:** `case-management-service`, Caseworker Workload Dashboard, Supervisor Approval Queue, Kafka event `ish.case.case.certified.v1`.

---

#### Sprint 6: Benefit Issuance, EBT Ledger & Payment Management
- **Functional Modules Covered:** **7. Benefit Issuance**, **24. Electronic Benefit Transfer (EBT)**, **25. Payment Management**, **28. Payment Reconciliation**.
- **Sprint Goal:** Build the financial disbursement engine, synthetic digital EBT accounts with transaction ledgers, ACH direct deposit batch generation, and bank clearing reconciliation.
- **Deliverables:** `benefit-payment-service`, synthetic POS debit simulator, monthly batch execution job, Kafka event `ish.pay.benefit.disbursed.v1`.

---

#### Sprint 7: Document Management, Notices & Multi-Channel Communications
- **Functional Modules Covered:** **6. Correspondence Management**, **10. Document Management**, **29. Notification Management**.
- **Sprint Goal:** Implement secure multi-part document upload with virus scanning simulation, PDF Notice of Action generation from dynamic templates, and multi-channel dispatch (Email/SMS).
- **Deliverables:** `document-correspondence-service`, PDF rendering pipeline, citizen document viewer.

---

#### Sprint 8: Change Reporting, Renewal / Recertification & Benefit Recovery
- **Functional Modules Covered:** **13. Renewal & Recertification**, **22. Change Reporting**, **26. Benefit Adjustment**, **27. Benefit Recovery**.
- **Sprint Goal:** Enable self-service change of circumstances, periodic passive/active recertification batch cycles, retroactive benefit adjustments, and automated overpayment recoupment plans.
- **Deliverables:** Citizen change reporting wizard, 10-day advance notice triggers, recovery claim ledger.

---

#### Sprint 9: Appeals, Grievances, Quality Assurance & Compliance
- **Functional Modules Covered:** **30. Appeals & Grievances**, **33. Quality Assurance**, **35. Compliance Management**, **38. Customer Support**.
- **Sprint Goal:** Deliver the administrative fair hearing appeals workflow with Aid-Paid-Pending flags, random QA case sampling, statutory timeliness compliance monitors, and customer service ticketing.
- **Deliverables:** Hearing Officer Dossier UI, QA Error Rate Reporting, Citizen Grievance Portal.

---

#### Sprint 10: Executive Analytics, Reporting, Archival & End-to-End Hardening
- **Functional Modules Covered:** **8. Reports**, **36. Data Archival**, **37. Dashboard and Analytics**.
- **Sprint Goal:** Deploy aggregated executive dashboards, statutory federal report generators, automated cold-storage data archival routines, and perform comprehensive end-to-end integration and load testing.
- **Deliverables:** Executive KPI Dashboard, automated archival batch script, end-to-end test suite execution report.

---

### 3. Strict Quality & Testing Mandate

```mermaid
flowchart TD
    Build["Code Implementation & PR"] --> Unit["1. Unit Tests (JUnit 5 + Mockito)\nTarget: > 85% Branch Coverage"]
    Unit --> Integration["2. Integration Tests (Testcontainers)\nReal MySQL + Real Kafka in Docker"]
    Integration --> Contract["3. REST API Contract & Schema Verification"]
    Contract --> E2E["4. End-to-End Flow Validation"]
    E2E --> Gate{"All Tests Executed\n& Passed 100%?"}
    Gate -->|No| Fix["HALT: Bug Fixing Report & Retest"]
    Fix --> Unit
    Gate -->|Yes| Merge["Approve Sprint Deliverable"]
```

> [!CAUTION]
> **Enterprise Testing Rule:**  
> In accordance with Section 8 of the Project Charter, **no test will ever be reported as passed unless it has actually been executed and verified in the terminal environment.** Any test failure will result in an immediate bug-fixing report, root-cause analysis, and re-execution before proceeding to subsequent modules.
