# Integrated Social Health (ISH) Benefits Management System
## Document 09: Java Backend & Enterprise Architecture Interview Preparation Guide

---

### 1. Purpose of This Guide

This guide is designed to empower you to articulate the architectural decisions, design patterns, and engineering tradeoffs made in the **ISH Benefits Management System** during high-level technical and architectural interviews. Every explanation connects concrete Java 17 / Spring Boot / Kafka / MySQL mechanisms directly to public sector benefits domain problems.

---

### 2. Core Architectural Questions & Model Answers

#### Q1: "Can you describe the high-level architecture of your project and why you chose microservices over a monolithic architecture?"
- **Model Answer:**  
  "I worked on an Integrated Social Health (ISH) Benefits Management System modeled after enterprise health and human services platforms. We decomposed 38 business functional areas into 8 bounded microservices—including Application Intake, Verification Integration, Eligibility Rules Engine, Case Management, and Payment Disbursement—fronted by a Spring Cloud API Gateway.
  
  We chose microservices rather than a monolith for three key business reasons:
  1. **Independent Scaling:** The Eligibility Calculation Engine is computationally intensive and experiences spikes during open enrollment or legislative policy shifts, whereas Payment Disbursement runs on fixed scheduled batch windows. Microservices allow us to scale the rules engine independently without provisioning redundant payment resources.
  2. **Fault Isolation:** External integrations with simulated state and federal wage databases are inherently prone to third-party timeouts. Isolating verifications in a dedicated microservice with circuit breakers guarantees that a slow external clearinghouse never blocks citizens from submitting new applications.
  3. **Strict Domain Boundaries & Data Governance:** Federal safety net policies mandate strict separation of duties and auditable ledgers. A Database-per-Service architecture guarantees that the Benefit & Payment ledger cannot be altered by arbitrary database writes from intake or triage modules."

---

#### Q2: "How do you handle distributed transactions across your microservices without two-phase commit (2PC)?"
- **Model Answer:**  
  "In a distributed microservice architecture, traditional two-phase commit (2PC) introduces severe latency, lock contention, and single points of failure. Instead, we implemented the **Saga Pattern (Choreography-based with Compensating Actions)** over **Apache Kafka**:
  
  When a citizen submits an application, `application-intake-service` commits the application locally and emits an `ApplicationSubmittedEvent`. Downstream, the `verification-integration-service` consumes this event, runs electronic wage/identity checks, and publishes a `VerificationCompletedEvent`. The `eligibility-rules-service` then calculates program eligibility and publishes an `EligibilityDeterminedEvent`.
  
  If a business validation fails downstream—for example, if a severe identity mismatch or fraudulent SSN is uncovered—the verification service emits a `VerificationFailedEvent`. Upstream services consume this compensating event: the Case Management service marks the case as `REJECTED_FLAGGED`, and the Document service automatically generates an adverse action notice. Every service maintains its own ACID boundary while achieving eventual consistency across the cluster."

---

#### Q3: "What is the Dual-Write problem, and how did you solve it when persisting data and publishing to Kafka?"
- **Model Answer:**  
  "The Dual-Write problem occurs when a service must both save state to a relational database and publish an event to a Kafka broker. If the database commit succeeds but Kafka crashes, or if Kafka accepts the message but the database transaction rolls back, the system enters an inconsistent state.
  
  To solve this, we implemented the **Transactional Outbox Pattern**:
  Instead of publishing directly to Kafka inside the Spring `@Transactional` service method, we write both the business entity (e.g., `Application`) and a corresponding outbox record into an `outbox_events` table within the **same local database transaction**. Because both inserts share a single MySQL transaction, they either succeed or roll back atomically.
  
  A lightweight background poller (or Debezium CDC) reads unpublished outbox rows, transmits them to Kafka, and upon receiving Kafka's acknowledgment (`acks=all`), updates the outbox status to `PUBLISHED`. This guarantees **at-least-once delivery** without distributed lock overhead."

---

#### Q4: "How do you ensure idempotency when Kafka consumers process duplicate messages?"
- **Model Answer:**  
  "Because Kafka guarantees at-least-once delivery during network retries or consumer group rebalances, consumers will occasionally receive duplicate events.
  
  To make our consumers strictly **idempotent**, we implemented the **Idempotent Consumer Pattern**:
  Every message contains a unique `eventId` in its metadata envelope. Each consuming microservice maintains an `idempotent_processed_events` table in its local database with a unique constraint on `(event_id, consumer_group)`.
  
  When a consumer receives a message, it executes the business update and inserts the `event_id` into `idempotent_processed_events` within the same database transaction. If a duplicate message arrives, the database throws a unique constraint violation (`DataIntegrityViolationException`), allowing the consumer to catch the error, acknowledge the message offset, and safely skip redundant execution without corrupting balances or case status."

---

#### Q5: "Why did you choose MySQL 8.0 over MongoDB for your primary data store?"
- **Model Answer:**  
  "In public sector health and human services platforms, transactional accuracy is paramount. Benefit determinations, double-entry payment ledgers, and household assistance groups require strict ACID compliance, row-level locking, and referential integrity within each domain.
  
  While MongoDB excels at unstructured document storage, modern **MySQL 8.0 natively supports the `JSON` data type** with virtual generated columns and JSON path indexing. This allowed us to store dynamic third-party clearinghouse responses and variable application questionnaires without sacrificing relational consistency or introducing the operational overhead and distributed transaction challenges of managing a separate MongoDB cluster alongside MySQL."

---

#### Q6: "How did you implement security, authentication, and RBAC across the microservices?"
- **Model Answer:**  
  "We implemented a stateless, token-based security architecture using **Spring Security 6.x and JWT**:
  1. **Edge Authentication:** The citizen or caseworker logs in via the `auth-user-service`. Passwords are verified using **BCrypt (work factor 12)**. Upon success, the service returns a signed JWT access token (15-minute TTL) and sets a secure `HttpOnly` refresh token cookie.
  2. **Gateway Authorization:** The Spring Cloud API Gateway validates the JWT signature, verifies it has not expired, and checks our **Redis blocklist** to ensure the token has not been revoked.
  3. **Downstream Propagation:** The Gateway forwards authenticated user identity, assigned roles (e.g., `ROLE_CASEWORKER`), and granular permissions via downstream HTTP headers (`X-User-Id`, `X-User-Roles`).
  4. **Method-Level Security:** Downstream Spring Boot microservices use `@PreAuthorize("hasAuthority('BENEFIT_AUTHORIZE')")` on sensitive controller and service methods.
  5. **Separation of Duties:** We enforce business rules programmatically; for example, a caseworker who calculates a benefit allotment $> \$1,000$ cannot approve their own case, requiring supervisor sign-off."

---

#### Q7: "How do you protect sensitive applicant information like SSNs in compliance with privacy regulations?"
- **Model Answer:**  
  "We enforce **Defense-in-Depth** for applicant Personally Identifiable Information (PII):
  1. **Encryption at Rest:** Sensitive identifiers like synthetic SSNs and banking account details are encrypted using **AES-256-GCM** before writing to MySQL using a JPA `AttributeConverter`.
  2. **Field-Level Masking:** DTOs return masked values by default (`***-**-1234`) using custom Jackson serializers. Only staff with explicit `UNMASK_PII` authority and an entered business justification can view plaintext values.
  3. **Blind Indexing:** To search applicants by SSN without decrypting the entire database table, we store a deterministic salted SHA-256 hash in an indexed column (`ssn_search_hash`), enabling $O(1)$ lookups."

---

#### Q8: "How does Redis fit into your architecture, and how do you handle cache invalidation?"
- **Model Answer:**  
  "We utilize Redis 7.x in three strategic areas:
  1. **Rule & FPL Guideline Caching:** Federal Poverty Guidelines and standard deductions are queried during every single application evaluation. We cache these under `ish:rules:fpl:{year}` using the Cache-Aside pattern with a 24-hour TTL.
  2. **Token Revocation (Blocklist):** When a user logs out or an account is suspended, the token's `jti` is stored in Redis with an expiration matching the token's remaining lifespan.
  3. **Distributed Rate Limiting:** The API Gateway leverages Redis token buckets to prevent brute-force attacks and API abuse.
  
  For cache invalidation, whenever a Policy Administrator updates an FPL threshold, the `eligibility-rules-service` publishes a `RulesUpdatedEvent` over Kafka. All listening instances evict the corresponding Redis cache keys immediately, ensuring zero stale policy calculations."

---

#### Q9: "What is the difference between Optimistic Locking and Pessimistic Locking, and where did you apply them?"
- **Model Answer:**  
  "In enterprise systems, concurrent modifications can cause lost updates:
  - **Optimistic Locking:** We use JPA `@Version` on entities like `Application` and `Case`. When a caseworker updates a case note or status, Hibernate checks that the version in the database matches the entity version. If another user modified the case in the interim, an `OptimisticLockException` is thrown, prompting the second user to refresh their view. We use this where contention is low to moderate to maximize read throughput.
  - **Pessimistic Locking:** In the `benefit-payment-service`, when updating an EBT ledger account balance or posting a disbursement, we use `@Lock(LockModeType.PESSIMISTIC_WRITE)` (`SELECT ... FOR UPDATE`). This places an exclusive row-level lock in MySQL, guaranteeing that two concurrent merchant debits or adjustments cannot calculate against an outdated ledger balance, preventing overdrafts or balance drift."

---

#### Q10: "How do you handle resilience when external third-party clearinghouses fail or respond slowly?"
- **Model Answer:**  
  "We use **Resilience4j** to implement the Circuit Breaker, Retry, and TimeLimiter patterns on all outbound integration calls:
  1. **TimeLimiter:** Every call to the synthetic external clearinghouse has a strict 3-second timeout.
  2. **Retry with Exponential Backoff:** Transient network errors retry up to 2 times with randomized jitter to prevent thundering herd problems.
  3. **Circuit Breaker:** If 50% of requests fail or time out within a sliding window of 10 calls, the circuit opens for 30 seconds. Calls immediately fail fast without consuming thread pools.
  4. **Graceful Fallback:** When the circuit is open, the application intake process does not fail. Instead, it marks the verification status as `PENDING_MANUAL_REVIEW`, schedules an asynchronous background retry task, and allows the citizen to complete their submission without interruption."

---

### 3. Sprint 1 Implemented Walkthrough (`auth-user-service` & `ish-common-security`)

#### Q11: Why did you use `Propagation.REQUIRES_NEW` on `AuditServiceImpl.recordEvent()` during login?
- **Answer:** "In `AuthServiceImpl.login()`, when a user enters a wrong password 5 times, we update `failedLoginAttempts`, set `accountLockedUntil`, save the `User`, and throw `AccountLockedException` (HTTP 423) or `InvalidCredentialsException` (HTTP 401). Two things matter here: first, `login()` uses `@Transactional(noRollbackFor = {InvalidCredentialsException.class, AccountLockedException.class})` so the lockout counter actually commits to MySQL. Second, `AuditServiceImpl.recordEvent()` runs in `@Transactional(propagation = Propagation.REQUIRES_NEW)` so even if an outer caller rolls back, the security audit entry in `audit_logs` is still persisted independently."

#### Q12: Why did you add `SecurityExceptionHandler` with `@Order(Ordered.HIGHEST_PRECEDENCE)` in `ish-common-security`?
- **Answer:** "Our `GlobalExceptionHandler` in `ish-common-dto` has a catch-all `@ExceptionHandler(Exception.class)` that returns HTTP 500. When Spring Security's `@PreAuthorize` throws `AccessDeniedException` or a filter delegates an `AuthenticationException` via `HandlerExceptionResolver`, a lower-precedence catch-all handler would intercept it and turn a `403` or `401` into a `500`. Giving `SecurityExceptionHandler` `@Order(Ordered.HIGHEST_PRECEDENCE)` ensures Spring Security exceptions always render as RFC 7807 `ProblemDetailResponse` with HTTP `401` or `403`."

#### Q13: How do you handle instant logout revocation in a stateless JWT system?
- **Answer:** "Every access and refresh token generated by `JwtTokenProvider` carries a unique `jti` UUID claim signed with HMAC-SHA512. On `POST /api/v1/auth/logout`, we extract both tokens' `jti` values and remaining TTLs and record them in `TokenRevocationStore` (`RedisTokenRevocationStore` using `SETEX ish:auth:revoked:{jti}` when Redis is enabled, or `InMemoryTokenRevocationStore` for local/H2 mode). `JwtAuthenticationFilter` checks `isTokenRevoked(jti)` on every incoming request, so a logged-out token is rejected immediately with `401 Unauthorized`."

#### Q14: How did you integrate Spring Cloud API Gateway with shared security libraries without WebFlux/Servlet conflicts?
- **Answer:** "Spring Cloud Gateway runs on reactive Netty/WebFlux, whereas `ish-common-security` transitively pulled in `spring-boot-starter-web` (Tomcat/Servlet) and `spring-boot-starter-data-jpa`. In `api-gateway/pom.xml`, we excluded `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, and `spring-boot-starter-security` from `ish-common-security` so `api-gateway` stays purely reactive while still reusing `JwtTokenProvider` and `TokenRevocationStore`. Our `JwtAuthenticationGatewayFilter` (`GlobalFilter`) validates the Bearer JWT at the perimeter, checks the revocation blocklist, and injects `X-User-Id`, `X-User-Name`, and `X-User-Roles` headers downstream—and in multi-JVM deployments, Redis is required so revocation written by `auth-user-service` is immediately visible to `api-gateway`."

---

### 4. Sprint 2 Implemented Walkthrough (`application-intake-service`)

#### Q15: How do you search for duplicate SSNs in `application-intake-service` when SSNs are encrypted with randomized AES-256-GCM?
- **Answer:** "Our `AesGcmAttributeConverter` uses a fresh 12-byte random IV on every encryption, so encrypting the same SSN twice produces two completely different ciphertexts—you cannot query `WHERE primary_applicant_ssn_encrypted = ?`. To solve that in `application-intake-service`, `SsnCryptoHelper` computes a deterministic salted SHA-256 blind index (`primary_applicant_ssn_search_hash`) stored in an indexed `VARCHAR(64)` column (`idx_app_ssn_hash`), alongside a display-only masked column (`***-**-1234`). Duplicate screening runs in $O(1)$ against that hash and checks whether any active application (`DRAFT`, `SUBMITTED`, `UNDER_REVIEW`, `APPROVED`) overlaps on `programs_requested`, returning HTTP `409 Conflict` (`DUPLICATE_APPLICATION_EXISTS`)."

#### Q16: How do you guarantee `ApplicationSubmitted` events aren't lost if Kafka is down during submission?
- **Answer:** "In `IntakeServiceImpl.submitApplication()`, we use the Transactional Outbox pattern via `ApplicationSubmittedEventPublisher`. Within the same ACID database transaction that updates the application status to `SUBMITTED` and computes the 7-day expedited vs. 30-day statutory deadline, we persist a `BaseDomainEvent` snapshot into the `outbox_events` table. When `ish.kafka.enabled=true`, it dispatches to `ish.app.application.submitted.v1` and marks `published = true` on broker acknowledgment."

---

### 5. Sprint 3 Implemented Walkthrough (`verification-integration-service`)

#### Q17: Why did you separate each external verification provider into its own `@Component` adapter bean for Resilience4j `@Retry` and `@CircuitBreaker`?
- **Answer:** "Spring AOP implements `@Retry` and `@CircuitBreaker` via runtime proxies around Spring beans (`spring-boot-starter-aop`). If a `@Service` calls one of its own private or same-class methods directly, Spring AOP self-invocation bypasses the proxy and neither retry nor circuit-breaker fallback executes. Isolating `SyntheticSsaProviderAdapter`, `SyntheticWageClearinghouseAdapter`, and `SyntheticAssetRegistryAdapter` behind provider interfaces (`IdentityVerificationProvider`, `WageVerificationProvider`, `AssetVerificationProvider`) guarantees every call crosses a proxy boundary, triggers retries with exponential backoff, and falls back to `PENDING_MANUAL_REVIEW` on `RequestFailedException` or `CallNotPermittedException`."

#### Q18: How do you handle external provider faults, discrepancies, and PII protection in `verification-integration-service`?
- **Answer:** "Each verification request records raw provider variance (`discrepancy_percentage`) alongside an overall outcome (`VERIFIED`, `DISCREPANCY_FLAGGED`, or `PENDING_MANUAL_REVIEW` when a circuit opens or fallback activates). Sensitive values such as SSNs are masked to `***-**-XXXX` before logging or persisting verification summaries, correlation IDs (`X-Correlation-ID`) flow from `api-gateway` through `CorrelationIdFilter` into MDC and audit logs, and supervisors (`ROLE_SUPERVISOR`, `ROLE_SYS_ADMIN`) can perform a documented override (`/{requestUuid}/override`) that updates the status to `OVERRIDDEN` and emits a `VerificationCompleted` outbox event on `ish.verif.verification.completed.v1`."

---

### 6. Sprint 4 Implemented Walkthrough (`eligibility-rules-service`)

#### Q19: How did you structure the Eligibility Rules Engine so rules stay maintainable and testable without brittle `if/else` chains?
- **Answer:** "In `eligibility-rules-service`, we applied the Strategy pattern via `ProgramRuleEvaluator` beans (`MedicaidRuleEvaluator`, `SnapRuleEvaluator`, `TanfRuleEvaluator`). `EligibilityServiceImpl` maps them cleanly by `ProgramType`, passes versioned JSON rule parameters from `RulesCatalogService` (cached via `EligibilityCacheConfig`) plus the household's 2026 FPL tier, and records every evaluated predicate into a `RuleStepTrace` log (`[PASS]/[FAIL]`, evaluated vs. threshold values) so caseworkers and auditors can see the exact statutory reason for every approval or denial."

#### Q20: Why do What-If simulations share the same engine as official determinations without polluting MySQL or Kafka?
- **Answer:** "Both `evaluateOfficial()` and `simulateWhatIf()` delegate to the identical deterministic `runRules()` pipeline so benefit amounts always match policy calculations to the cent. Only `evaluateOfficial()` (guarded to staff/policy roles via `@PreAuthorize`) writes `eligibility_determinations` rows and appends a `RULES_DETERMINED` `BaseDomainEvent` to `outbox_events` inside an ACID transaction, while `simulateWhatIf()` runs read-only and returns transient trace breakdowns without mutating state."

---

### 7. Sprint 5 Implemented Walkthrough (`case-management-service`)

#### Q21: How is the Four-Eyes Separation of Duties rule enforced for high-benefit (> $1,000/month) cases?
- **Answer:** "When `CaseServiceImpl.openCase()` detects `monthlyBenefitAmount > $1,000.00`, it marks `supervisorApprovalRequired = true`, sets `caseStatus = PENDING_SUPERVISOR_APPROVAL`, and creates an urgent `SUPERVISOR_SIGNOFF` task without emitting `CASE_CERTIFIED`. Even if an employee holds both `ROLE_CASEWORKER` and `ROLE_SUPERVISOR` authorities, `supervisorApprove()` explicitly validates `supervisor.equalsIgnoreCase(assignedCaseworker)` and `certifiedBy`—throwing `BusinessRuleViolationException` (HTTP `422 Unprocessable Entity`) if they match. Only a distinct supervisor can transition the case to `ACTIVE` and publish `ish.case.certified.v1`."

---

### 8. Sprint 6 Implemented Walkthrough (`benefit-payment-service`)

#### Q22: How do you prevent double-disbursement of EBT benefits when payment requests or monthly batches are retried?
- **Answer:** "`payment_transactions` enforces a `UNIQUE KEY uk_txn_idempotency (idempotency_key)` constraint, and `PaymentServiceImpl.postLedgerTransaction()` looks up `findByIdempotencyKey(idemKey)` before touching the balance. If the key already exists (such as a retried API call or re-run of `BATCH-CASE-2026-xxxxx-2026-12`), it returns the original committed transaction with `idempotentReplay = true` without mutating `current_balance` or writing a duplicate `outbox_events` record. Combined with debit overdraft protection (`available < requested` -> `422`), the double-entry EBT ledger stays strictly balanced."

---

### 9. Sprint 7 Implemented Walkthrough (`document-correspondence-service`)

#### Q23: How did you harden document upload and download endpoints against malicious files and unauthorized cross-citizen access?
- **Answer:** "In `DocumentCorrespondenceServiceImpl.uploadDocument()`, we enforce a strict MIME allowlist (`application/pdf`, `image/png`, `image/jpeg`, `text/plain`), reject empty uploads and `..` path-traversal filenames (`StringUtils.cleanPath`), generate a UUID-prefixed safe storage filename on disk, and record a cryptographic `SHA-256` digest (`sha256_checksum`). Both metadata and binary download (`/{documentUuid}/download`) invoke `enforceOwnerOrStaff()` so citizens can only download their own files while staff/auditors can review and verify across cases."

---

### 10. Sprint 8 Implemented Walkthrough (Lifecycle Changes, Recertifications & Recovery)

#### Q24: How does overpayment recoupment integrate cleanly with the double-entry EBT ledger without exceeding statutory monthly limits?
- **Answer:** "`OverpaymentService.executeRecoupment()` validates that the requested recoupment does not exceed the claim's statutory `monthly_recoupment_cap` (default 10%, throwing `422 BusinessRuleViolationException` otherwise) and caps the final deduction at `remaining_balance`. It delegates directly to `PaymentService.postLedgerTransaction()` using `LedgerEntryType.RECOUPMENT_DEBIT` and the caller's `idempotencyKey`, so balance subtraction, overdraft guard, outbox event persistence, and claim status transition (`RECOVERING` -> `PAID_IN_FULL`) execute inside one ACID transaction."

---

### 11. Sprint 9 Implemented Walkthrough (Fair Hearings, QA, Compliance & Support)

#### Q25: How did your live Gateway E2E verification catch a subtle RBAC mismatch during Sprint 9?
- **Answer:** "Initially we guarded the Fair Hearing ruling endpoint with `ROLE_HEARING_OFFICER`, which passed unit MockMvc tests using synthetic JWT claims. However, during our live 3-service E2E run against `auth-user-service`, user provisioning failed silently when assigning `ROLE_HEARING_OFFICER` because `V2__seed_reference_roles.sql` defines the statutory role as `ROLE_APPEALS_OFFICER`, surfacing as a `401` at the Gateway. Standardizing `@PreAuthorize("hasAnyRole('APPEALS_OFFICER',...)")` across backend controllers and Angular guards resolved the contract mismatch immediately."

---

### 12. Sprint 10 Implemented Walkthrough (`reporting-analytics-service`)

#### Q26: How does `reporting-analytics-service` support executive dashboards and regulated report exports without impacting transactional OLTP tables?
- **Answer:** "`reporting-analytics-service` maintains dedicated denormalized rollup tables (`daily_program_metrics` and `report_export_audit`) in `ish_analytics_db` on port `8088`, isolated via database-per-service architecture. `AnalyticsService.getExecutiveDashboard()` aggregates caseload throughput, approval ratios, disbursements, and 7-day expedited SLA compliance across MEDICAID, SNAP, and TANF, while `streamCsvReport()` streams RFC-4180 CSV batches directly to the HTTP output stream and persists an immutable audit record in `report_export_audit`."

---

### 13. Infrastructure, Schema Validation, Resilience & Production Hardening Walkthrough

#### Q27: How did end-to-end Flyway + Hibernate schema validation uncover a subtle JPA mapping bug across `OutboxEvent` entities?
- **Answer:** "When running `Flyway.migrate()` followed by `spring.jpa.hibernate.ddl-auto=validate` under H2's `MODE=MYSQL` dialect, Hibernate threw a `SchemaManagementException` (`found [VARCHAR], expecting [longtext (Types#CLOB)]`) on `OutboxEvent.payload` in `eligibility-rules-service`, `case-management-service`, `benefit-payment-service`, and `document-correspondence-service`. Although `V1` Flyway SQL declared `payload LONGTEXT`, Hibernate `@Lob` maps to `Types#CLOB` while `LONGTEXT` reports as `Types#LONGVARCHAR`. Removing `@Lob` while preserving `columnDefinition = "LONGTEXT"` aligned JPA metadata validation across all 8 schemas."

#### Q28: How does the platform stay operational during a Redis outage?
- **Answer:** "Two critical paths depend on Redis (`api-gateway`/`auth-user-service` token revocation and `eligibility-rules-service` rules cache). `RedisTokenRevocationStore` catches `DataAccessException` on `revokeToken()` and `isTokenRevoked()` and falls back to a thread-safe `InMemoryTokenRevocationStore` so logout and Gateway token checks never fail with HTTP 500 during a Redis outage, automatically checking both stores during recovery. Similarly, `EligibilityCacheConfig` registers `JavaTimeModule` for `LocalDate`/`Instant` serialization and overrides `CachingConfigurer.errorHandler()` with a lenient `CacheErrorHandler` so cache read/write errors fall through cleanly to MySQL."

#### Q29: How did you verify reliable Transactional Outbox publishing and idempotent Kafka consumption without Docker?
- **Answer:** "All 6 domain publishers serialize event envelopes cleanly via `KafkaTemplate<String, String>` (preventing `ClassCastException` with Spring Boot's default `StringSerializer`), backed by `OutboxRelayScheduler` (`@Scheduled`) for retry recovery of unpublished `outbox_events` rows. On the consumer side, `AnalyticsDomainEventConsumer` (`reporting-analytics-service`) listens on all 6 domain event topics and persists every `eventId` in `processed_events` (`V3__add_processed_events_table.sql`), skipping duplicate broker redeliveries cleanly. Both components are tested end-to-end against a real `@EmbeddedKafka` broker (`KafkaOutboxRelayIntegrationTest` and `KafkaConsumerIntegrationTest`)."

#### Q30: How did you prevent out-of-memory errors on large analytics CSV exports and benefit ledger queries?
- **Answer:** "`AnalyticsService.streamCsvReport()` fetches `DailyProgramMetric` rows in bounded 500-row `PageRequest` slices and streams sanitized rows directly through a `BufferedWriter` over `HttpServletResponse.getOutputStream()`, keeping JVM heap bounded regardless of historical dataset size. In `benefit-payment-service`, `runMonthlyPayoutBatch()` similarly iterates active benefit accounts in 500-row pages, `getMyLedgerSummary()` caps recent statements to the latest 50 rows, and `GET /api/v1/payments/case/{caseNumber}/paged` exposes bounded `PagedResponse<PaymentTransactionResponse>` queries."
