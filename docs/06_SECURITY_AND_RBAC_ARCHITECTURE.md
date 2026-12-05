# Integrated Social Health (ISH) Benefits Management System
## Document 06: Security, Authentication & RBAC Architecture

---

### 1. Enterprise Security Principles

The ISH platform operates under the **Defense-in-Depth** and **Zero Trust** security paradigms. In government benefit systems, confidentiality of citizen financial data, integrity of eligibility logic, and non-repudiation of financial disbursements are legal mandates.

```mermaid
graph TD
    Client["Browser / Angular SPA"] -->|"HTTPS / TLS 1.3"| Gateway["Spring Cloud API Gateway"]
    
    subgraph SecurityPerimeter ["Gateway Security Layer"]
        Gateway -->|"1. Rate Limiting (Redis Bucket)"| RL["Rate Limiter"]
        Gateway -->|"2. JWT Signature & Expiry Check"| JWT["JWT Validator"]
        Gateway -->|"3. Redis Token Blocklist Check"| BL["Revocation Blocklist"]
    end
    
    Gateway -->|"Injects Claims: X-User-Id, X-User-Roles, X-Correlation-Id"| InternalSvc["Downstream Microservices"]
    
    subgraph MicroserviceSecurity ["Service Security Layer"]
        InternalSvc -->|"Method Security (@PreAuthorize)"| RBAC["Spring Security RBAC"]
        InternalSvc -->|"AES-256 DB Encryption"| DB[("MySQL Database")]
        InternalSvc -->|"Kafka Event Signing"| Kafka["Kafka Broker"]
    end
```

---

### 2. Authentication & Token Lifecycle Strategy

1. **JWT Architecture:**
   - **Access Token:** Short-lived (15 minutes). Signed using **HMAC-SHA512** (or asymmetric **RSA-256**). Contains claims:
     - `sub`: User UUID
     - `email`: Citizen or staff email
     - `roles`: Array of assigned roles (`["ROLE_CASEWORKER"]`)
     - `permissions`: Fine-grained authorities (`["APP_READ", "ELIG_EVALUATE"]`)
     - `jti`: Unique token identifier for instantaneous revocation
   - **Refresh Token:** Long-lived (7 days). Stored securely as an `HttpOnly`, `SameSite=Strict`, `Secure` cookie to prevent cross-site scripting (XSS) extraction.
2. **Instant Token Revocation (Blocklist Pattern):**
   - When a user logs out or is suspended by an administrator, the token's `jti` is pushed to Redis with an expiration matching the token's remaining TTL: `SETEX ish:auth:revoked:{jti} 900 "revoked"`.
   - The API Gateway executes an ultra-fast in-memory check ($< 1\text{ms}$) on each incoming request.
3. **Password Security:**
   - Passwords hashed using **BCrypt** with an algorithmic work factor of **12** rounds.
   - Account lockout policy: 5 consecutive failed login attempts locks the account for 30 minutes, preventing brute-force attacks.

---

### 3. Role-Based Access Control (RBAC) Permission Matrix

The following matrix defines permissions across the 38 functional modules for all system personas:

| Functional Area | `ROLE_CITIZEN` | `ROLE_CASEWORKER` | `ROLE_SUPERVISOR` | `ROLE_APPEALS_OFFICER` | `ROLE_QA_AUDITOR` | `ROLE_POLICY_ADMIN` | `ROLE_FINANCE_OFFICER` | `ROLE_SYS_ADMIN` |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **1. Administration** | - | - | - | - | - | View | - | Full |
| **2. User Management** | Self Profile | - | Team View | - | - | - | - | Full |
| **3. Application Intake** | Create/View Self | Full Entry | View/Review | View Evidence | Audit Read | - | - | - |
| **4. Data Collection** | Self Edit | Full Edit | Review | Review | Audit Read | - | - | - |
| **5. Eligibility Engine** | View Outcome | Execute | Override/Sign | Review History| Audit Read | Simulate | - | - |
| **6. Correspondence** | View Received | Generate/Send | Review | Review Notice | Audit Read | Edit Templates | - | - |
| **7. Benefit Issuance** | View Summary | - | Authorize >$1k| - | Audit Read | - | Execute Batch | - |
| **8. Reports** | - | Caseload View| Unit Analytics| Hearing Stats | QA Reports | Policy Impact | Financial Ledgers| System Logs |
| **9. Case Management** | View Own Case | Full Casework | Reassign/Review| Snapshot View| Audit Read | - | - | - |
| **10. Document Mgmt** | Upload/View Own| Upload/Verify | Review | Review Evidence| Audit Read | - | - | Storage Admin |
| **11. Appointments** | View/Reschedule| Manage Slots | Reassign | - | - | - | - | - |
| **12. Task Management**| - | Work Assigned | Assign/Triage | - | - | - | - | - |
| **13. Recertification**| Submit Renewal | Process | Review | Review | Audit Read | - | - | - |
| **14. Status Tracking**| Public/Own View| Full Tracking | Full Tracking | Tracking View | Tracking View | - | - | - |
| **15-18. Verifications**| Upload Proof | Review/Override| Sign Override| Review | Audit Read | - | - | - |
| **19. External Gateway**| - | - | - | - | - | - | - | Config/Retry |
| **20. Rules Config** | - | - | - | - | - | Full Config | - | - |
| **21. Duplicate Detect**| - | Review Flags | Override | - | - | - | - | - |
| **22. Change Reports** | Submit Change | Review/Act | Review | - | - | - | - | - |
| **23. Calculation** | View Breakdown | Trigger Calc | Review | Audit Calc | Audit Read | Test Matrix | - | - |
| **24-28. Financials** | View EBT Ledger| - | Review Overpmt| - | Fiscal Audit | - | Full Ledgers | - |
| **29. Notifications** | Manage Prefs | Send Alert | - | - | - | - | - | Template Admin|
| **30. Appeals** | File Appeal | Defend Agency | Review Dossier| Conduct/Rule | Audit Read | - | - | - |
| **31. Audit Trail** | - | - | Unit Logs | Hearing Logs | Full Audit Read| - | Fiscal Audit | Full Read |
| **32. RBAC Management** | - | - | - | - | - | - | - | Full Control |
| **33. Quality Assurance**| - | - | Ack Findings | - | Sample & Audit| - | - | - |
| **34. Supervisor Sign**| - | Request Sign | Approve/Reject| - | - | - | - | - |
| **35. Compliance** | - | - | Monitor | Monitor | Monitor | Review | - | Compliance Log|
| **36. Archival** | - | - | - | - | - | - | - | Run Lifecycle |
| **37. Dashboards** | Citizen Home | Caseworker KPIs| Supervisor KPIs| Hearing KPIs | QA Dashboard | Policy Stats | Financial KPIs | Health Monitor|
| **38. Support** | Create Ticket | - | - | - | - | - | - | Agent Reply |

---

### 4. Synthetic PII Protection & Field-Level Masking

In compliance with federal privacy guidelines (HIPAA/FERPA/IRS Pub 1075 standards), sensitive citizen identifiers must never be exposed in plaintext logs, database queries, or unauthorized UI views:

1. **Storage-at-Rest Encryption:**
   - Synthetic SSNs, Driver's License Numbers, and Bank Account details are encrypted using **AES-256-GCM** with a master key injected via environment variables:
   ```java
   @Convert(converter = AesGcmAttributeConverter.class)
   @Column(name = "primary_applicant_ssn_encrypted")
   private String ssnEncrypted;
   ```
2. **Deterministic Search Hash:**
   - To enable fast indexing without decrypting all database rows, a salted SHA-256 hash column (`ssn_search_hash`) is indexed for exact lookups.
3. **Field-Level UI Masking:**
   - Data transfer objects (DTOs) default to returning masked representations (`***-**-1234`).
   - Only caseworkers with explicit `UNMASK_PII` authority who provide a business justification (logged in the audit trail) can view the unmasked value.

---

### 5. Separation of Duties (Four-Eyes Principle)

To safeguard against internal fraud and collusion, the system enforces **Separation of Duties** programmatically:
- A caseworker who initiates or calculates a benefit determination exceeding \$1,000/month **cannot** approve or certify that same determination.
- The approval endpoint verifies:
  ```java
  if (approvalRequest.getCaseworkerId().equals(currentUser.getId())) {
      throw new SecurityViolationException("Separation of Duties Violation: Caseworkers cannot approve their own determinations.");
  }
  ```
- Appeals hearing officers cannot rule on cases from county offices where they served as caseworkers within the preceding 12 months.

---

### 6. Immutable Audit Trail Architecture

Every state mutation in the system triggers an asynchronous audit event dispatched to the `ish.audit.security.event.v1` Kafka topic.

```mermaid
flowchart LR
    User["Caseworker / Citizen Action"] --> Controller["REST Controller"]
    Controller --> Service["Service Business Logic"]
    Service -->|"1. Commit Data Transaction"| MySQL[("Local Service MySQL")]
    Service -->|"2. Publish Audit Record"| Kafka["Kafka Topic: ish.audit.security.event.v1"]
    Kafka --> AuditConsumer["Audit Trail Consumer (auth-user-service)"]
    AuditConsumer -->|"Append-Only Insert"| AuditTable[("audit_logs Table")]
```

#### Audit Event Model:
- **Timestamp:** UTC ISO-8601 server timestamp.
- **Correlation ID:** End-to-end trace UUID.
- **Actor:** User UUID, IP Address, User Agent, Active Role.
- **Action:** E.g., `APPLICATION_SUBMITTED`, `BENEFIT_OVERRIDE_APPROVED`, `EBT_MANUAL_ADJUSTMENT`.
- **Target Entity:** Entity Type + Primary Key.
- **State Diff:** JSON patch representing exact before-and-after values.
- **Database Permissions:** The database user utilized by the audit ingestion service possesses `INSERT` and `SELECT` privileges only; `UPDATE` and `DELETE` privileges are strictly revoked at the database user account level.
