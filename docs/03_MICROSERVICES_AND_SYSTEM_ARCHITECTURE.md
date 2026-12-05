# Integrated Social Health (ISH) Benefits Management System
## Document 03: Microservices & System Architecture Specification

---

### 1. Architectural Principles & Patterns

The ISH Benefits Management platform is engineered according to proven enterprise architectural patterns:

1. **Domain-Driven Design (DDD) Bounded Contexts:** The 38 business functional areas are logically organized into **8 cohesive microservices** plus an API Gateway. Grouping is based on high transactional cohesion, shared aggregate roots, and independent business lifecycles.
2. **Database-per-Service Pattern:** Each microservice completely owns its private data store. Direct cross-database joins or foreign keys across service boundaries are strictly forbidden. All cross-boundary data access occurs via REST APIs or Kafka events.
3. **CQRS & Asynchronous Event-Driven Architecture (EDA):** State mutations publish domain events onto **Apache Kafka**. Services consume events to update their private read models or trigger downstream workflows.
4. **Transactional Outbox Pattern:** To ensure atomic persistence and message publishing without two-phase commit (2PC) bottlenecks, domain events are written to an `outbox_events` table in the same local database transaction as the business entity, then relayed to Kafka by an asynchronous worker or CDC engine.
5. **API Gateway Pattern:** A single entry point for all client traffic handles TLS termination, JWT token validation, distributed rate limiting, CORS, and path-based routing.
6. **Resilience & Fault Isolation:** Non-blocking asynchronous messaging isolates failures; synchronous inter-service REST calls are protected by **Resilience4j** circuit breakers and retry policies.

---

### 2. Service Decomposition & Port Allocation

The 38 business functional areas are partitioned across the following 8 microservices and supporting infrastructure:

```mermaid
graph TD
    Client["Angular 17+ SPA Client"] -->|HTTPS| Gateway["API Gateway (Port 8080)"]

    subgraph ServiceMesh ["Core ISH Microservices Mesh"]
        Gateway -->|/api/v1/auth/**| SvcAuth["1. auth-user-service\n(Port 8081)\n[Admin, User Mgmt, RBAC, Security Audit]"]
        Gateway -->|/api/v1/applications/**| SvcApp["2. application-intake-service\n(Port 8082)\n[Intake, Data Collection, Household, Duplicates, Change Reports]"]
        Gateway -->|/api/v1/verifications/**| SvcVerif["3. verification-integration-service\n(Port 8083)\n[Identity, Income, Asset, External Mock Hubs]"]
        Gateway -->|/api/v1/eligibility/**| SvcRules["4. eligibility-rules-service\n(Port 8084)\n[Rules Engine, FPL Config, Benefit Calculation]"]
        Gateway -->|/api/v1/cases/**| SvcCase["5. case-management-service\n(Port 8085)\n[Case Lifecycle, Tasks, Appointments, Renewal, Appeals, QA, Supervisor Approval]"]
        Gateway -->|/api/v1/payments/**| SvcPay["6. benefit-payment-service\n(Port 8086)\n[Benefit Issuance, EBT Ledger, Direct Deposit, Adjustments, Recovery, Reconciliation]"]
        Gateway -->|/api/v1/documents/**| SvcDoc["7. document-correspondence-service\n(Port 8087)\n[Document Upload, Notices/Correspondence, Notifications]"]
        Gateway -->|/api/v1/reports/**| SvcRep["8. reporting-analytics-service\n(Port 8088)\n[Reports, Dashboards, Compliance, Archival]"]
    end

    Kafka["Apache Kafka Message Broker\n(Port 9092)"]
    Redis["Redis In-Memory Cache\n(Port 6379)"]

    SvcAuth <--> Kafka
    SvcApp <--> Kafka
    SvcVerif <--> Kafka
    SvcRules <--> Kafka
    SvcCase <--> Kafka
    SvcPay <--> Kafka
    SvcDoc <--> Kafka
    SvcRep <--> Kafka

    SvcAuth <--> Redis
    SvcRules <--> Redis
    SvcRep <--> Redis
```

#### Detailed Service Mapping Table:

| Microservice Name | Port | Database Schema | Functional Areas Covered (From 38 Scope) |
| :--- | :--- | :--- | :--- |
| **`api-gateway`** | 8080 | N/A (Stateless) | Cross-cutting routing, rate limiting, JWT validation, CORS, correlation tracing. |
| **`auth-user-service`** | 8081 | `ish_auth_db` | **1. Administration**, **2. User Management**, **31. Audit Trail Management**, **32. Role-Based Access Control (RBAC)**. |
| **`application-intake-service`**| 8082 | `ish_application_db` | **3. Application Registration**, **4. Data Collection**, **14. Application Status Tracking**, **17. Household Management**, **21. Duplicate Application Detection**, **22. Change Reporting**, **38. Customer Support**. |
| **`verification-integration-service`**| 8083 | `ish_verification_db` | **15. Identity Verification**, **16. Income Verification**, **18. Asset Verification**, **19. External Data Integration**. |
| **`eligibility-rules-service`**| 8084 | `ish_eligibility_db` | **5. Eligibility Determination**, **20. Rules Configuration**, **23. Benefit Calculation**. |
| **`case-management-service`** | 8085 | `ish_case_db` | **9. Case Management**, **11. Appointment Management**, **12. Task & Workload Management**, **13. Renewal & Recertification**, **30. Appeals & Grievances**, **33. Quality Assurance**, **34. Supervisor Approval**, **35. Compliance Management**. |
| **`benefit-payment-service`** | 8086 | `ish_payment_db` | **7. Benefit Issuance**, **24. Electronic Benefit Transfer (EBT)**, **25. Payment Management**, **26. Benefit Adjustment**, **27. Benefit Recovery**, **28. Payment Reconciliation**. |
| **`document-correspondence-service`**| 8087 | `ish_document_db` | **6. Correspondence Management**, **10. Document Management**, **29. Notification Management**. |
| **`reporting-analytics-service`**| 8088 | `ish_analytics_db` | **8. Reports**, **36. Data Archival**, **37. Dashboard and Analytics**. |

---

### 3. Inter-Service Communication Strategy

Enterprise systems distinguish sharply between **synchronous request-response** and **asynchronous event-driven** interactions:

#### A. Synchronous REST (Spring Cloud OpenFeign / WebClient)
- **Used when:** An immediate, blocking response is strictly necessary to proceed with user interaction.
- **Example:**
  - `application-intake-service` calls `eligibility-rules-service` (`POST /api/v1/eligibility/evaluate`) when a caseworker clicks "Simulate Eligibility" to immediately see potential allotment breakdowns.
- **Resilience Guard:** All Feign clients are wrapped with `@CircuitBreaker(name = "serviceName")` and `@TimeLimiter(name = "serviceName")`. If the downstream service does not respond within 2.0 seconds, the circuit opens and returns a predefined fallback response or cached result.

#### B. Asynchronous Event-Driven Messaging (Apache Kafka)
- **Used when:** Decoupled, high-throughput, eventual consistency workflows occur (90% of business lifecycle transitions).
- **Example:** When an application is submitted, `application-intake-service` does NOT wait for verification, eligibility, case creation, and notice generation in a single HTTP request. It saves the application, commits the transaction, writes to the Outbox, and returns `201 Created` with the Application Reference ID immediately. Downstream services react asynchronously.

```mermaid
sequenceDiagram
    autonumber
    participant AppSvc as Application Intake Svc
    participant Kafka as Apache Kafka Broker
    participant VerifSvc as Verification Svc
    participant CaseSvc as Case Management Svc
    participant DocSvc as Document & Notice Svc

    AppSvc->>Kafka: Publish: "application-submitted-topic"
    par Verification Reaction
        Kafka->>VerifSvc: Consume: ApplicationSubmittedEvent
        VerifSvc->>VerifSvc: Query Synthetic SSA & Wage Hubs
        VerifSvc->>Kafka: Publish: "verification-completed-topic"
    and Case Initialization
        Kafka->>CaseSvc: Consume: ApplicationSubmittedEvent
        CaseSvc->>CaseSvc: Create Case Skeleton & Triage Task
    and Citizen Acknowledgment
        Kafka->>DocSvc: Consume: ApplicationSubmittedEvent
        DocSvc->>DocSvc: Send Submission Receipt SMS/Email
    end
```

---

### 4. Kafka Event Topography & Topics

All Kafka topics adhere to strict enterprise naming conventions: `ish.<domain>.<entity>.<event-type>.v1`.

| Topic Name | Producer Service | Consumer Services | Event Payload Description | Key Partitioning Strategy |
| :--- | :--- | :--- | :--- | :--- |
| `ish.app.application.submitted.v1` | `application-intake-service` | `verification-integration-service`, `case-management-service`, `document-correspondence-service` | Full snapshot of registered application, household members, income declarations. | `applicationId` |
| `ish.verif.verification.completed.v1` | `verification-integration-service` | `case-management-service`, `eligibility-rules-service` | SSN validity flag, wage discrepancy %, asset ceiling verification outcome. | `applicationId` |
| `ish.rules.eligibility.determined.v1`| `eligibility-rules-service` | `case-management-service`, `reporting-analytics-service` | Approved/Denied flags per program, calculated net income, certified allotment amount. | `caseId` / `applicationId` |
| `ish.case.case.certified.v1` | `case-management-service` | `benefit-payment-service`, `document-correspondence-service`, `reporting-analytics-service` | Case ID, certified program lines, monthly dollar allotment, benefit start date. | `caseId` |
| `ish.pay.benefit.disbursed.v1` | `benefit-payment-service` | `document-correspondence-service`, `reporting-analytics-service`, `case-management-service` | Payment Reference ID, disbursement channel (EBT/ACH), dollar amount, trace code. | `caseId` |
| `ish.case.change.reported.v1` | `application-intake-service` | `case-management-service`, `eligibility-rules-service` | Reported change details (new income, departed member, new address). | `caseId` |
| `ish.audit.security.event.v1` | All Microservices | `auth-user-service` (Audit Engine) | Structured audit log entry: actor, action, previous state, new state, correlation ID. | `correlationId` |

#### Idempotency, DLQ & Consumer Guarantee:
- Every consumer maintains an `idempotent_processed_events` table storing `(event_id, consumer_group, processed_at)`.
- If a duplicate message arrives from Kafka (due to rebalance or network retry), the consumer detects the existing `event_id` in its local database transaction and silently skips re-execution, preventing double-processing.
- **Dead Letter Queue (DLQ) & Retry Strategy:**  
  Consumers configure Spring Kafka's `DefaultErrorHandler` with a `FixedBackOff(1000L, 3)` (3 retries with 1-second backoff). Unrecoverable failures are routed to dedicated Dead Letter Queue topics suffixed with `.DLQ` (e.g., `ish.app.application.submitted.v1.DLQ`) for operator inspection without stalling message partition processing.
- **Dedicated Consumer Group Naming:**  
  Each microservice subscribes with its own isolated consumer group (`<service-name>-<event-name>-group`, e.g., `case-service-app-submitted-group`), ensuring independent offset tracking across independent domains.
- **Infrastructure Simplification (Kafka KRaft & Docker DNS):**  
  Apache Kafka 3.x operates in **KRaft mode (Kafka Raft)**, eliminating the overhead of running a ZooKeeper container. Inter-service discovery is handled natively via **Docker Compose DNS** (`http://auth-user-service:8081`), eliminating the need for an external Netflix Eureka discovery server and reducing memory footprints.

---

### 5. Distributed Transaction Management: Choreography Saga

Because distributed transactions spanning multiple databases cannot use traditional ACID two-phase commit (2PC) at scale, ISH implements the **Saga Pattern (Choreography-based with Compensating Actions)**:

```mermaid
flowchart TD
    S1["Step 1: Application Intake Svc\nSaves Application & Publishes ApplicationSubmittedEvent"]
    S2["Step 2: Verification Svc\nExecutes SSA/Wage Checks\nPublishes VerificationCompletedEvent"]
    S3["Step 3: Eligibility Rules Svc\nCalculates Eligibility & Benefits\nPublishes EligibilityDeterminedEvent"]
    S4["Step 4: Case Management Svc\nFinalizes Case Record & Generates Notice Task"]
    
    FailVerif{"Verification\nFailed / Invalid SSN?"}
    Comp1["Compensating Action:\nCase Svc sets Application to REJECTED_FRAUD\nDoc Svc issues Notice of Denial"]

    S1 --> S2
    S2 --> FailVerif
    FailVerif -->|Yes| Comp1
    FailVerif -->|No| S3
    S3 --> S4
```

1. **Forward Path:** Each service executes its local transaction, updates its local database, and emits a Kafka event that triggers the next step.
2. **Compensating Path (Rollback):** If a business invariant fails downstream (e.g., fraudulent identity or invalid income threshold), a compensating event (`EligibilityFailedEvent` or `VerificationRejectedEvent`) is published. Upstream services consume this event and transition their state to `CANCELLED` or `REJECTED`, logging the reason.

---

### 6. Caching Strategy with Redis

Redis 7.x is deployed as a high-performance in-memory cache to reduce load on the MySQL relational databases:

```mermaid
graph LR
    API["Client Request"] --> Gateway["API Gateway"]
    Gateway --> Svc["Microservice"]
    Svc -->|"1. Check Cache"| Redis[("Redis Cache")]
    Redis -.->|"Cache Hit (Return < 2ms)"| Svc
    Svc -->|"Cache Miss (Fetch)"| MySQL[("MySQL Relational DB")]
    MySQL -->|"Write to Cache & Return"| Redis
```

#### Cache Allocations & Eviction Policies:
1. **Rule Tables & FPL Limits (`ish:rules:fpl:{year}:{householdSize}`):**
   - **TTL:** 24 Hours.
   - **Invalidation:** Evicted whenever a Policy Administrator updates FPL thresholds via `RulesUpdatedEvent`.
2. **Revoked JWT Tokens (Blocklist) (`ish:auth:revoked:{jwtJti}`):**
   - **TTL:** Matches remaining token expiration time (e.g., up to 15 minutes).
   - **Lookup:** Gateway checks Redis before forwarding any authenticated request.
3. **Reference Data & Dropdown Codes (`ish:ref:counties`, `ish:ref:programs`):**
   - **TTL:** 12 Hours.
4. **Real-Time Analytics Metrics (`ish:analytics:dashboard:daily`):**
   - **TTL:** 10 Minutes with automated cache warming on background schedules.

---

### 7. Observability, Logging & Tracing

Enterprise distributed systems require transparent telemetry across all network hops:

```mermaid
flowchart LR
    Browser["Angular App"] -->|"HTTP Header:\nX-Correlation-Id"| Gateway["Spring Cloud Gateway"]
    Gateway -->|"Propagates Header"| Svc1["Application Intake Svc"]
    Svc1 -->|"Kafka Header:\nX-Correlation-Id"| Broker["Kafka Broker"]
    Broker -->|"Consumes Header"| Svc2["Verification Svc"]
    
    Gateway -.-> Log["Centralized Structured JSON Logs\n(Elasticsearch / Loki)"]
    Svc1 -.-> Log
    Svc2 -.-> Log
```

1. **Distributed Tracing:**
   - Every request entering the `api-gateway` is assigned a UUID `X-Correlation-Id` if not already present.
   - Using **Micrometer Tracing** (Brave / OpenTelemetry bridge), the correlation ID is automatically injected into all SLF4J MDC (Mapped Diagnostic Context) log entries and forwarded in all HTTP headers and Kafka message metadata headers.
2. **Structured Logging:**
   - All services log in Logstash-compatible JSON format:
   ```json
   {
     "@timestamp": "2026-11-18T17:45:00.123Z",
     "level": "INFO",
     "service": "application-intake-service",
     "correlationId": "c8a491e0-76bc-49b8-a6d1-945761a29301",
     "thread": "http-nio-8082-exec-4",
     "logger": "com.ish.intake.service.ApplicationServiceImpl",
     "message": "Application registered successfully. APP-ID: APP-2026-98124",
     "actor": "applicant.john@example.com"
   }
   ```
3. **Health & Metrics:**
   - Every microservice exposes Spring Boot Actuator endpoints:
     - `/actuator/health/liveness` (Kubernetes Liveness probe)
     - `/actuator/health/readiness` (Checks MySQL, Kafka, and Redis connectivity)
     - `/actuator/prometheus` (Exposes Micrometer counters, timers, and JVM memory pools)
