# Integrated Social Health (ISH) Benefits Management System
## Document 02: Business Requirements Document (BRD) & Module Catalogue

---

### 1. Document Control & Metadata

- **Project Name:** Integrated Social Health (ISH) Benefits Management System
- **Document Version:** 1.0.0
- **Document Status:** Baseline Planning Draft
- **Authors:** Senior Business Analyst, Product Owner, Solution Architect
- **Classification:** Public Portfolio & Architectural Reference

---

### 2. Business Context & Strategic Drivers

Modern social assistance administration faces significant systemic challenges:
1. **Administrative Delays:** Manual document review and paper verification create backlogs exceeding 30 to 45 statutory processing days.
2. **Improper Payments:** Complex, shifting federal income guidelines lead to inadvertent underpayments or costly overpayments that require years of recoupment.
3. **Fragmented Citizen Experience:** Applicants often have to apply separately for healthcare, food assistance, and cash aid, repeating documentation submission across multiple disparate systems.
4. **Lack of Transparency:** Citizens have little visibility into the status of their pending cases, overwhelming agency call centers with repetitive status inquiries.

The ISH platform directly resolves these bottlenecks through a modern **single-application intake**, an **automated deterministic rules engine**, **instant synthetic verification integration**, and an **event-driven lifecycle pipeline**.

---

### 3. Comprehensive Stakeholder & Role Matrix

| Role Code | Role Name | Primary Responsibility | Key System Operations |
| :--- | :--- | :--- | :--- |
| `ROLE_CITIZEN` | Registered Citizen / Applicant | Primary beneficiary or head of household seeking public support. | Submit applications, upload documents, check status, report life changes, view benefit ledger, file appeals. |
| `ROLE_AUTH_REP` | Authorized Representative | Legal guardian, power of attorney, or designated social worker. | Manage application and receive correspondence on behalf of citizen with verified authorization documentation. |
| `ROLE_CASEWORKER` | Eligibility Caseworker | Operational line staff processing benefit applications. | Review flagged verifications, conduct interviews, execute eligibility determinations, issue notices, triage expedited cases. |
| `ROLE_SUPERVISOR` | Unit Case Supervisor | Frontline team leader overseeing caseworker performance. | Approve benefit allotments exceeding \$1,000/mo, review contested denials, reassign tasks, monitor unit SLA timers. |
| `ROLE_APPEALS_OFFICER`| Fair Hearing Appeals Officer | Independent quasi-judicial administrative law official. | Schedule hearings, examine historical eligibility snapshots, uphold or overturn adverse agency decisions. |
| `ROLE_QA_AUDITOR` | Quality Assurance Auditor | Internal compliance inspector verifying payment accuracy. | Pull random sample of completed cases, review rule accuracy, file internal finding reports. |
| `ROLE_POLICY_ADMIN`| Policy & Rules Administrator | Legal and regulatory policy steward. | Configure annual Federal Poverty Levels (FPL), update standard deduction tables, maintain notice template texts. |
| `ROLE_FINANCE_OFFICER`| Financial Reconciliation Officer | Fiscal controller managing disbursements and recoveries. | Execute batch payment runs, reconcile EBT ledger returns, set up overpayment recovery plans. |
| `ROLE_SYS_ADMIN` | System Administrator | IT operations and platform administrator. | Manage staff accounts, assign RBAC roles, inspect system health, trigger data archival policies. |

---

### 3.1 Critical Statutory & Procedural Business Functions

To ensure realistic enterprise fidelity, the system incorporates four vital public assistance statutory mandates:

1. **Expedited / Emergency Service Triage (7-Day SNAP Rule):**  
   Applications undergo automated pre-screening during intake. If a household has gross monthly income $< \$150$ and liquid cash $< \$100$, or combined income and liquid resources are less than monthly rent/mortgage plus utilities, the application is tagged `EXPEDITED_PROCESSING`. Statutory federal law requires expedited food assistance to be certified and available within **7 calendar days** (vs. 30 standard days).
2. **Master Person Index (MPI) / Golden Citizen Identity Resolution:**  
   Citizens often interact with the agency over many years across changing household configurations. The MPI engine uses deterministic (SSN + DOB) and probabilistic (Soundex name + address) matching to bind incoming applicants to a permanent **Golden Citizen ID**, preventing fragmented client histories.
3. **Authorized Representative Management:**  
   Citizens who are disabled, institutionalized, or elderly may designate an Authorized Representative (`ROLE_AUTH_REP`) via verified legal designation. The system grants the representative proxy portal access, dispatches dual copies of all notices, and links the representative's identity to the audit trail.
4. **Advance Adverse Action Notice Period (10-Day Due Process Rule):**  
   Under constitutional due process standards, when an agency action reduces or terminates an active benefit, the action cannot take fiscal effect immediately. The system enforces an automated **10-day advance notice period**. If the citizen files an appeal within this 10-day window, benefits continue without reduction pending the hearing verdict (**Aid Paid Pending**).

---

### 4. Non-Functional Requirements (NFRs)

```mermaid
mindmap
  root((ISH Non-Functional Requirements))
    Performance
      API 95th Percentile < 250ms
      Rules Calculation < 80ms
      Batch Payment 100k records in 15min
    Security
      JWT with RS256/HS512 Signatures
      Bcrypt Work Factor 12
      Field-Level PII Masking
      OWASP Top 10 Compliance
    Availability & Resilience
      99.9% Uptime Target
      Stateless Microservices for Horizontal Scaling
      Resilience4j Circuit Breakers with Fallbacks
    Auditability
      Append-Only Immutable Audit Logs
      7-Year Regulatory Retention
      Correlation IDs Across All Services
```

1. **Latency & Throughput:**
   - Citizen-facing REST APIs must respond in under 250ms at the 95th percentile under normal operational loads (up to 500 concurrent active users).
   - The Eligibility Calculation Engine must evaluate an entire household of 6 members across 3 distinct benefit programs in under 80ms.
2. **Availability & Fault Tolerance:**
   - Designed for 99.9% availability during business hours (7:00 AM – 9:00 PM local time).
   - If third-party synthetic verification interfaces time out, the application intake process must still complete successfully and asynchronously queue a background verification task without throwing a 500 error to the citizen.
3. **Data Security & Privacy:**
   - All REST traffic over HTTPS/TLS 1.3.
   - Passwords hashed using BCrypt (salt factor 12).
   - Sensitive synthetic identifiers (SSN, Bank Account Numbers) stored encrypted at rest (AES-256) and masked (`***-**-1234`) on all user interfaces and logs.
4. **Audit & Traceability:**
   - 100% of state change transactions (application status updates, eligibility outcomes, payments, supervisor overrides) must emit an immutable `AuditEvent` recording timestamp, actor ID, IP address, previous state, and new state.
   - Every request is tagged with an `X-Correlation-Id` header at the API Gateway, propagated through HTTP headers and Kafka headers across all microservices.

---

### 5. The 38 Functional Areas – Comprehensive Module Catalogue

The 38 business functional areas are documented below with their business purpose, real-world value, user roles, inputs, outputs, core rules, and dependencies.

---

#### 1. Administration
- **Business Purpose:** Centralized administrative control center for global system configuration, operational switches, and legislative reference parameters.
- **Business Benefits:** Eliminates the need to redeploy code when administrative metadata, holiday calendars, or agency office locations change.
- **Target Users:** System Administrator (`ROLE_SYS_ADMIN`), Policy Administrator (`ROLE_POLICY_ADMIN`).
- **Inputs:** Office locations, county configurations, working calendar, system parameters (e.g., max attachment size, session timeouts).
- **Outputs:** System configuration cache, operational parameter updates.
- **Core Business Rules:** System parameters must be audited upon change; sensitive flags require supervisor dual-approval.
- **Dependencies:** None (Core foundational service).

#### 2. User Management
- **Business Purpose:** Provision, modify, deactivate, and manage profiles of agency staff (caseworkers, supervisors, hearing officers) and citizens.
- **Business Benefits:** Enforces organizational hierarchy, credential lifecycle, and secure access across internal agency departments.
- **Target Users:** System Administrator, Unit Supervisors.
- **Inputs:** Staff name, email, employee ID, assigned county/district office, supervisor ID, temporary delegation dates.
- **Outputs:** Active user profile, generated temporary credentials, user lifecycle events (`UserCreatedEvent`, `UserDeactivatedEvent`).
- **Core Business Rules:** Inactive accounts after 90 days are automatically disabled; passwords must expire every 60 days for agency staff.
- **Dependencies:** Role-Based Access Control (#32), Audit Trail (#31).

#### 3. Application Registration
- **Business Purpose:** First-touch digital intake where an applicant initiates a benefit request and receives an official, traceable Application Reference Number (e.g., `APP-2026-98124`).
- **Business Benefits:** Provides immediate receipt acknowledgment, starts the statutory processing clock (30-day decision deadline), and creates the persistent intake dossier.
- **Target Users:** Citizen (`ROLE_CITIZEN`), Caseworker (for paper application manual entry).
- **Inputs:** Applicant primary name, synthetic SSN, date of birth, residential address, contact number, programs requested (Medical, Food, Cash).
- **Outputs:** Unique Application ID, submission timestamp, statutory due date, `ApplicationRegisteredEvent`.
- **Core Business Rules:** An applicant cannot have two pending applications for the same program concurrently; application date is stamped with server-validated UTC time.
- **Dependencies:** User Management (#2), Duplicate Application Detection (#21).

#### 4. Data Collection
- **Business Purpose:** Guided, multi-step dynamic collection of comprehensive household data required for statutory eligibility evaluation.
- **Business Benefits:** Validates completeness in real time, preventing incomplete applications from entering the casework pipeline.
- **Target Users:** Citizen, Intake Specialist.
- **Inputs:** Household composition, member relationships, employment records, self-employment earnings, unearned income (pensions, child support), liquid assets, monthly shelter costs, utility expenses, medical expenses.
- **Outputs:** Complete Application Intake Data Model (JSON schema), validation status, missing information flags.
- **Core Business Rules:** Income amounts must be annualized/monthly standardized; expenses must be categorized into mandatory vs. discretionary; all household members must declare tax filing status.
- **Dependencies:** Application Registration (#3), Household Management (#17).

#### 5. Eligibility Determination
- **Business Purpose:** Automated deterministic evaluation engine that runs statutory program policies against household data to decide eligibility (Eligible vs. Ineligible).
- **Business Benefits:** Delivers instant, unbiased, transparent decisions; eliminates human calculation errors; ensures 100% compliance with federal policy.
- **Target Users:** Automated System Worker, Caseworker.
- **Inputs:** Standardized household income, verified asset totals, household size, program requested, Federal Poverty Level table for active program year.
- **Outputs:** Eligibility Outcome: `Status` (APPROVED / DENIED), `DenialReasonCode`, `CertifiedPeriodStart`, `CertifiedPeriodEnd`, `EligibilityDeterminationRecord`.
- **Core Business Rules:** Income must not exceed statutory percentage of FPL; liquid assets must not exceed asset ceiling; non-citizens without eligible immigration status cannot receive full benefits.
- **Dependencies:** Data Collection (#4), Rules Configuration (#20), Verification Services (#15, #16, #18).

#### 6. Correspondence Management
- **Business Purpose:** Automated generation, rendering, and archiving of formal, legally binding written notices (Notices of Action).
- **Business Benefits:** Satisfies constitutional Due Process requirements; clearly informs citizens of benefit awards, denials, rights to a fair hearing, and verification deadlines.
- **Target Users:** Automated Engine, Caseworkers, Citizen (viewing notice history).
- **Inputs:** Case metadata, applicant name and address, program decision details, appeal rights text, notice template ID.
- **Outputs:** Rendered PDF document, persistent correspondence log, `NoticeGeneratedEvent`.
- **Core Business Rules:** Denials must include exact statutory legal citations and appeal submission deadlines (typically 90 days from notice date); notices must be generated within 24 hours of decision.
- **Dependencies:** Eligibility Determination (#5), Document Management (#10), Notification Management (#29).

#### 7. Benefit Issuance
- **Business Purpose:** Translates approved eligibility determinations into authorized monthly disbursement line items ready for fiscal execution.
- **Business Benefits:** Bridges policy decisions with accounting ledgers; guarantees that no money is disbursed without an active, certified eligibility record.
- **Target Users:** Automated Batch Engine, Financial Controller.
- **Inputs:** Case ID, Program Code, Household Size, Certified Allotment Amount, Issuance Month/Year.
- **Outputs:** Scheduled Benefit Issuance Line Items, `BenefitIssuedEvent`.
- **Core Business Rules:** Issuance cannot occur if the case is under sanction or suspension; retroactive benefits must be calculated separately from regular monthly recurring allotments.
- **Dependencies:** Eligibility Determination (#5), Benefit Calculation (#23), Payment Management (#25).

#### 8. Reports
- **Business Purpose:** Generates operational, fiscal, and regulatory compliance reports for agency leadership and federal oversight bodies.
- **Business Benefits:** Provides visibility into operational backlogs, application volumes, average processing days, approval/denial ratios, and financial burn rates.
- **Target Users:** Agency Executives, Supervisors, QA Auditors, State/Federal Reporting Officers.
- **Inputs:** Date range, program filter, office/county filter, report category (Timeliness Report, Benefit Expenditure Report, Error Rate Report).
- **Outputs:** Exportable CSV, PDF, and interactive tabular aggregated summaries.
- **Core Business Rules:** Aggregated reports must not expose unmasked individual PII; reports must reflect real-time read replicas or analytics data warehouse snapshots.
- **Dependencies:** Case Management (#9), Payment Management (#25), Audit Trail (#31).

#### 9. Case Management
- **Business Purpose:** The central operational nervous system of the agency; maintains the master, persistent lifecycle of an approved household’s assistance case.
- **Business Benefits:** Unifies multiple application cycles, ongoing changes, caseworker case notes, and active programs under a single permanent Case Number (e.g., `CAS-2026-44012`).
- **Target Users:** Caseworker, Case Supervisor.
- **Inputs:** Approved application records, caseworker narrative case notes, change reports, recertification submissions.
- **Outputs:** Master Case Record, Case Status (`ACTIVE`, `SUSPENDED`, `PENDING_RENEWAL`, `CLOSED`), Case History Timeline.
- **Core Business Rules:** A case can contain multiple program benefit lines with independent renewal dates; closing one program (e.g., SNAP) does not automatically close independent programs (e.g., Medicaid).
- **Dependencies:** Application Registration (#3), Eligibility Determination (#5).

#### 10. Document Management
- **Business Purpose:** Secure digital repository for receiving, indexing, virus-scanning, categorizing, and retrieving citizen verification evidence.
- **Business Benefits:** Eliminates lost paper files, facilitates remote caseworker reviews, and builds an organized documentary evidence archive.
- **Target Users:** Citizen (uploader), Caseworker (reviewer).
- **Inputs:** File binary (PDF, PNG, JPG), document type metadata (`PAYSTUB`, `TAX_RETURN`, `UTILITY_BILL`, `ID_PROOF`), Application/Case ID.
- **Outputs:** Secure Document UUID, metadata record, Document Verification Status (`PENDING_REVIEW`, `ACCEPTED`, `REJECTED`).
- **Core Business Rules:** Files must be restricted to 10MB; allowed formats: PDF, JPEG, PNG; documents must be scanned and marked with clean virus inspection status.
- **Dependencies:** Case Management (#9), Application Registration (#3).

#### 11. Appointment Management
- **Business Purpose:** Schedules, reschedules, tracks, and manages mandatory citizen eligibility interviews (in-person or telephone).
- **Business Benefits:** Optimizes caseworker calendar utilization, reduces citizen no-show rates via automated reminders, and documents interview compliance.
- **Target Users:** Intake Specialist, Caseworker, Citizen.
- **Inputs:** Case ID, caseworker calendar availability, interview type (`PHONE`, `IN_PERSON`), requested date/time slot.
- **Outputs:** Confirmed appointment record, calendar invite, SMS/Email reminder trigger.
- **Core Business Rules:** SNAP applications require an interview within 30 days unless expedited (within 7 days); missed interviews automatically trigger a "Notice of Missed Interview" (NOMI).
- **Dependencies:** Case Management (#9), Task Management (#12), Notification Management (#29).

#### 12. Task and Workload Management
- **Business Purpose:** Automatically creates, prioritizes, assigns, and tracks operational tasks for agency staff based on lifecycle triggers.
- **Business Benefits:** Prevents cases from stalling; dynamically balances workloads across available caseworkers; alerts supervisors to approaching statutory deadlines.
- **Target Users:** Caseworker, Unit Supervisor.
- **Inputs:** Triggering events (e.g., `DocumentUploadedEvent`, `ChangeReportedEvent`, `VerificationTimeoutEvent`), caseworker team capacity.
- **Outputs:** Task queue items, priority scores, due dates, task status (`NEW`, `IN_PROGRESS`, `COMPLETED`, `ESCALATED`).
- **Core Business Rules:** Tasks approaching 48 hours to statutory SLA deadline are flagged red; unworked tasks after 5 business days escalate to unit supervisor.
- **Dependencies:** Case Management (#9), User Management (#2).

#### 13. Renewal and Recertification
- **Business Purpose:** Governs periodic reassessment of active beneficiaries (e.g., every 6 or 12 months) to ensure continuing statutory eligibility.
- **Business Benefits:** Prevents ineligible individuals from continuing to receive benefits while ensuring eligible families maintain uninterrupted safety net support.
- **Target Users:** Automated Scheduled Batch, Citizen, Caseworker.
- **Inputs:** Case certification end date, updated household income/asset declaration, verification documents.
- **Outputs:** Renewal packet notice, Recertification eligibility decision, updated certification period or case closure.
- **Core Business Rules:** Passive renewal (ex-parte) attempted first using electronic data sources; if electronic data matches within 10%, renewal is automated without citizen action; otherwise, citizen is given 30 days to complete renewal form.
- **Dependencies:** Case Management (#9), Eligibility Determination (#5), Correspondence Management (#6).

#### 14. Application Status Tracking
- **Business Purpose:** Public and authenticated self-service tracking interface allowing applicants to view real-time progress of their submission.
- **Business Benefits:** Dramatically reduces agency call center inquiry load by providing 24/7 transparent milestone tracking.
- **Target Users:** Citizen, Customer Support Agent.
- **Inputs:** Application Reference Number + synthetic SSN / DOB verification.
- **Outputs:** Visual milestone tracker: `SUBMITTED` $\to$ `UNDER_VERIFICATION` $\to$ `INTERVIEW_SCHEDULED` $\to$ `DECISION_RENDERED`.
- **Core Business Rules:** Unauthenticated public tracking displays status milestones only without revealing sensitive financial or household member details.
- **Dependencies:** Application Registration (#3), Case Management (#9).

#### 15. Identity Verification
- **Business Purpose:** Validates the legal identity, SSN authenticity, and citizenship/residency status of all declared household members.
- **Business Benefits:** Prevents identity theft, synthetic identity fraud, and phantom beneficiary enrollments.
- **Target Users:** Verification Integration Service, Caseworker.
- **Inputs:** Full legal name, synthetic SSN, date of birth, state ID / Driver's license number.
- **Outputs:** Verification result (`VERIFIED`, `UNCONFIRMED`, `DECEASED_MATCH`), discrepancy score.
- **Core Business Rules:** Primary applicant identity must be verified before eligibility determination can finalize; minor discrepancy (e.g., hyphenated surname) creates a caseworker review task rather than outright denial.
- **Dependencies:** Application Registration (#3), External Data Integration (#19).

#### 16. Income Verification
- **Business Purpose:** Cross-references citizen self-reported income against electronic employer clearinghouses and state wage databases.
- **Business Benefits:** Eliminates under-reporting of wages, verifies gross vs. net earnings, and accelerates processing time.
- **Target Users:** Verification Integration Service, Caseworker.
- **Inputs:** Household member SSNs, declared employer names, declared monthly pay amounts.
- **Outputs:** Electronic wage record, variance percentage (`MATCH`, `REASONABLE_COMPATIBILITY`, `DISCREPANCY`).
- **Core Business Rules:** If self-reported income and electronic wage data differ by less than 10%, self-attestation is accepted without requiring paper paystubs (Reasonable Compatibility Rule).
- **Dependencies:** Data Collection (#4), External Data Integration (#19).

#### 17. Household Management
- **Business Purpose:** Models complex family relationships, tax dependencies, and living arrangements within a single residence.
- **Business Benefits:** Correctly establishes who must be included in mandatory filing units (e.g., parents and biological children) vs. optional assistance groups (e.g., roomers, elderly relatives).
- **Target Users:** Citizen, Caseworker.
- **Inputs:** Roster of individuals residing at address, relationship matrix (Spouse, Child, Parent, Roommate), shared meal preparation declaration.
- **Outputs:** Composition Graph, Assistance Group Roster, Categorical Eligibility designations.
- **Core Business Rules:** Spouses and natural/adoptive children under age 22 living together must be in the same SNAP assistance group regardless of meal separation claims.
- **Dependencies:** Data Collection (#4).

#### 18. Asset Verification
- **Business Purpose:** Validates liquid and countable assets (checking accounts, savings accounts, stocks, secondary vehicles) against program statutory thresholds.
- **Business Benefits:** Guarantees that public funds are directed to individuals who meet legal need criteria rather than those with substantial hidden liquid wealth.
- **Target Users:** Verification Integration Service, Caseworker.
- **Inputs:** Declared financial institution accounts, account balances, vehicle titles, real property ownership records.
- **Outputs:** Total Countable Asset Value, Asset Eligibility Flag (`PASS` / `FAIL`).
- **Core Business Rules:** Primary residence and one standard household vehicle are excluded from countable assets; liquid savings above \$2,750 (\$4,250 for seniors) trigger SNAP asset ineligibility.
- **Dependencies:** Data Collection (#4), External Data Integration (#19).

#### 19. External Data Integration
- **Business Purpose:** Centralized integration gateway coordinating secure outbound API calls to simulated state/federal clearinghouses.
- **Business Benefits:** Isolates external system interfaces behind standard REST contracts with circuit breakers, retry policies, and synthetic mock responses.
- **Target Users:** Internal Microservices.
- **Inputs:** Outbound verification queries (SSN lookup, wage query, DMV title query).
- **Outputs:** Standardized integration responses, transmission logs, error fault records.
- **Core Business Rules:** All outbound calls must enforce a 3-second timeout; 3 consecutive timeouts trigger a circuit-breaker fallback to asynchronous queued polling.
- **Dependencies:** None (Outbound gateway layer).

#### 20. Rules Configuration
- **Business Purpose:** Administrative policy workbench where legal parameters, income limits, and Federal Poverty Level (FPL) figures are maintained.
- **Business Benefits:** Allows rapid policy updates whenever federal or state guidelines change without recompiling or redeploying software code.
- **Target Users:** Policy Administrator (`ROLE_POLICY_ADMIN`).
- **Inputs:** Annual FPL dollar matrices by household size, standard utility allowance amounts, deduction percentages, effective start/end dates.
- **Outputs:** Versioned Rule Configuration Records, Cache Invalidation Events (`RulesUpdatedEvent`).
- **Core Business Rules:** Rule configurations must be versioned with explicit effective date ranges; retroactive rule changes are prohibited unless marked with an explicit legislative correction flag.
- **Dependencies:** Administration (#1).

#### 21. Duplicate Application Detection
- **Business Purpose:** Pre-intake algorithmic screening that identifies whether an incoming application matches an existing active case or another pending submission.
- **Business Benefits:** Prevents double-dipping, duplicate file creation, and administrative waste before casework begins.
- **Target Users:** Automated Intake Pipeline, Caseworker.
- **Inputs:** Incoming applicant SSN, first name, last name, date of birth, address string.
- **Outputs:** Match Score (0 – 100%), Match Type (`EXACT_SSN`, `FUZZY_DEMOGRAPHIC`, `NO_MATCH`), Matching Case ID.
- **Core Business Rules:** An exact match on SSN + Program blocks direct submission and prompts citizen to access existing case; a fuzzy demographic score $>85\%$ creates a Caseworker De-duplication Task.
- **Dependencies:** Application Registration (#3), Case Management (#9).

#### 22. Change Reporting
- **Business Purpose:** Self-service and caseworker interface for reporting changes in household circumstances (income increase/decrease, address move, birth of child, loss of job).
- **Business Benefits:** Keeps case records accurate in real time; triggers automated re-determination of benefit amounts to prevent overpayments or underpayments.
- **Target Users:** Citizen, Caseworker.
- **Inputs:** Case ID, change category (`INCOME`, `ADDRESS`, `HOUSEHOLD_MEMBER`), effective date, supporting documentation.
- **Outputs:** Change Request Record, Automated Impact Assessment, Task for Caseworker Review, `CaseChangeReportedEvent`.
- **Core Business Rules:** Beneficiaries must report income changes exceeding \$100/month within 10 days of the change; changes that increase benefits must take effect the following month; changes reducing benefits require a 10-day advance notice.
- **Dependencies:** Case Management (#9), Eligibility Determination (#5), Correspondence Management (#6).

#### 23. Benefit Calculation
- **Business Purpose:** Mathematical computation module that determines the exact monthly dollar allotment for approved households.
- **Business Benefits:** Provides mathematically transparent, formula-driven allotment numbers based on net income and statutory household maximums.
- **Target Users:** Automated Engine, Caseworker.
- **Inputs:** Household size, gross income, allowable deductions (earned income deduction, standard deduction, excess shelter deduction, dependent care deduction).
- **Outputs:** Calculated Net Monthly Income, Calculated Allotment Dollar Amount, Calculation Breakdown Worksheet.
- **Core Business Rules:** For SNAP: $Allotment = MaxAllotment(HouseholdSize) - (0.30 \times NetIncome)$; minimum statutory benefit applies for 1-2 person households.
- **Dependencies:** Eligibility Determination (#5), Rules Configuration (#20).

#### 24. Electronic Benefit Transfer (EBT)
- **Business Purpose:** Manages digital benefit accounts, simulated EBT card credentials, and electronic balance ledgers for nutritional and cash benefits.
- **Business Benefits:** Emulates modern electronic debit card disbursement infrastructure; tracks balance credits, debits, and balance inquiries.
- **Target Users:** Citizen, Financial Controller, POS Simulator.
- **Inputs:** Case ID, Primary Beneficiary ID, authorized monthly allotment dollar amount.
- **Outputs:** Digital EBT Account Number, Current Ledger Balance, Transaction Statement History.
- **Core Business Rules:** SNAP funds can only be redeemed for qualified food items; EBT transactions cannot draw the ledger balance below \$0.00.
- **Dependencies:** Benefit Issuance (#7), Payment Management (#25).

#### 25. Payment Management
- **Business Purpose:** Centralized financial ledger orchestrating payment disbursement schedules, bank direct deposits, and check warrant files.
- **Business Benefits:** Ensures accurate, timely financial transactions with full double-entry accounting reconciliation.
- **Target Users:** Financial Controller, Automated Batch Service.
- **Inputs:** Approved benefit issuance items, citizen disbursement preference (EBT vs. Direct Deposit ACH).
- **Outputs:** Daily batch payment files, payment confirmation numbers, payment status (`SCHEDULED`, `PROCESSING`, `CLEARED`, `FAILED`).
- **Core Business Rules:** Disbursements over \$1,500 require dual financial authorization; payments must be batched 48 hours prior to the 1st of the calendar month.
- **Dependencies:** Benefit Issuance (#7), Electronic Benefit Transfer (#24).

#### 26. Benefit Adjustment
- **Business Purpose:** Manages formal adjustments to past benefit disbursements, including retroactive supplemental payments and corrective offsets.
- **Business Benefits:** Corrects administrative calculation errors, honors retroactive appeal decisions, and maintains mathematical integrity.
- **Target Users:** Caseworker, Financial Controller, Supervisor.
- **Inputs:** Case ID, adjustment reason (`AGENCY_ERROR`, `APPEAL_REVERSAL`, `COURT_ORDER`), adjustment amount, effective period.
- **Outputs:** Adjustment Ledger Entry, One-Time Supplemental Payment, Citizen Adjustment Explanation Notice.
- **Core Business Rules:** Underpayments caused by agency error must be restored up to 12 months retroactively; requires supervisor sign-off.
- **Dependencies:** Payment Management (#25), Supervisor Approval (#34).

#### 27. Benefit Recovery
- **Business Purpose:** Tracks, manages, and executes recoupment of overpaid benefits resulting from citizen failure to report or agency error.
- **Business Benefits:** Recovers state and federal funds; ensures compliance with statutory overpayment collection mandates.
- **Target Users:** Financial Recovery Specialist, Caseworker.
- **Inputs:** Overpayment Claim ID, total overpaid amount, cause category (`CLIENT_ERROR`, `AGENCY_ERROR`, `INTENTIONAL_FRAUD`), repayment agreement terms.
- **Outputs:** Active Recoupment Plan, monthly allotment deduction percentage, recovery tracking ledger.
- **Core Business Rules:** For active cases, recoupment is automatically recovered via a mandatory 10% or 20% reduction of continuing monthly benefits until paid in full; for inactive cases, installment payment plans are established.
- **Dependencies:** Payment Management (#25), Benefit Adjustment (#26), Case Management (#9).

#### 28. Payment Reconciliation
- **Business Purpose:** Daily and monthly automated reconciliation between agency payment authorizations and external banking / EBT settlement clearing files.
- **Business Benefits:** Detects uncashed warrants, returned ACH deposits, fraudulent transaction claims, and accounting discrepancies.
- **Target Users:** Financial Reconciliation Officer, QA Auditor.
- **Inputs:** Authorized disbursement files, bank settlement response files, EBT network clearing files.
- **Outputs:** Reconciliation Dashboard, Variance Report, Exception Queue for Unmatched Items.
- **Core Business Rules:** Any variance between authorized amount and cleared amount $> \$0.00$ halts automated closeout and triggers an urgent reconciliation investigation task.
- **Dependencies:** Payment Management (#25), Electronic Benefit Transfer (#24).

#### 29. Notification Management
- **Business Purpose:** Multi-channel notification dispatch service (Email, SMS, In-App Web Push) notifying citizens of important case events.
- **Business Benefits:** Keeps citizens informed in real time, drastically improving interview attendance and timely submission of renewal verification.
- **Target Users:** Citizen, System Automated Workflows.
- **Inputs:** Citizen notification preferences, recipient contact info, message template key, template parameters.
- **Outputs:** Dispatched notification record, delivery status (`SENT`, `DELIVERED`, `FAILED`), retry logs.
- **Core Business Rules:** Notifications must respect citizen communication preferences (e.g., SMS vs. Email); sensitive financial or medical details are never sent in plaintext SMS/Email (only generic alerts prompting portal login).
- **Dependencies:** User Management (#2), Correspondence Management (#6).

#### 30. Appeals and Grievances
- **Business Purpose:** Manages administrative fair hearings when a citizen challenges an adverse agency action (denial, reduction, or termination of benefits).
- **Business Benefits:** Upholds citizen constitutional due process; provides transparent legal review and tracking of administrative hearing verdicts.
- **Target Users:** Citizen (appellant), Appeals Hearing Officer, Caseworker.
- **Inputs:** Case ID, appeal filing statement, reason for dispute, request for Aid Paid Pending (continuation of benefits during appeal).
- **Outputs:** Formal Appeal Case Dossier, Hearing Date/Time, Final Administrative Hearing Order (`UPHELD`, `OVERTURNED`, `WITHDRAWN`).
- **Core Business Rules:** Citizens have 90 days from notice date to file an appeal; if filed within 10 days of reduction notice, benefits can continue unchanged pending the hearing outcome ("Aid Paid Pending").
- **Dependencies:** Case Management (#9), Correspondence Management (#6), Supervisor Approval (#34).

#### 31. Audit Trail Management
- **Business Purpose:** Immutable, centralized chronological recording of every security, administrative, and data change event across all services.
- **Business Benefits:** Fulfills federal audit mandates, supports forensic security investigations, and proves compliance during federal quality reviews.
- **Target Users:** Security Officer, QA Auditor, System Administrator.
- **Inputs:** Event type, Actor ID, Actor IP, Timestamp, Microservice Source, Old Entity State, New Entity State, Correlation ID.
- **Outputs:** Read-only immutable audit log table, searchable audit trail UI, automated anomaly alerts.
- **Core Business Rules:** Audit trail entries are strictly append-only; update and delete permissions on audit records are completely revoked at the database privilege level.
- **Dependencies:** None (Universal cross-cutting service).

#### 32. Role-Based Access Control (RBAC)
- **Business Purpose:** Manages fine-grained permission assignments, security role definitions, and API authorization enforcement.
- **Business Benefits:** Guarantees principle of least privilege, preventing unauthorized viewing of confidential welfare records or unauthorized benefit disbursements.
- **Target Users:** Security Administrator, System Administrator.
- **Inputs:** Role definitions, Permission mappings (`CAN_APPROVE_BENEFITS`, `CAN_OVERRIDE_RULES`, `CAN_VIEW_SSN`), User role assignments.
- **Outputs:** JWT claims payload, API endpoint authorization enforcement, UI menu visibility rules.
- **Core Business Rules:** A user must possess both the assigned role and active status to receive a valid JWT; supervisors cannot approve their own casework actions (Separation of Duties).
- **Dependencies:** User Management (#2).

#### 33. Quality Assurance (QA)
- **Business Purpose:** Random case sampling and programmatic auditing tool to evaluate caseworker accuracy and rules engine performance against federal error thresholds.
- **Business Benefits:** Prevents federal fiscal sanctions by identifying systemic training or policy calculation gaps early.
- **Target Users:** QA Auditor, Quality Assurance Supervisor.
- **Inputs:** Monthly sample percentage (e.g., random 2% of all processed cases), completed case files.
- **Outputs:** QA Audit Review File, Error Finding Records (`UNDERISSUANCE`, `OVERISSUANCE`, `PROCEDURAL_ERROR`), Accuracy Metrics.
- **Core Business Rules:** Cases audited by QA are selected via pseudo-random cryptographic sampling; findings require formal rebuttal or acknowledgment by the unit supervisor within 14 days.
- **Dependencies:** Case Management (#9), Eligibility Determination (#5), Benefit Calculation (#23).

#### 34. Supervisor Approval
- **Business Purpose:** Dual-authorization approval workflow for actions that exceed standard caseworker authority or trigger risk indicators.
- **Business Benefits:** Prevents fraud, enforces fiscal controls, and ensures high-impact decisions receive managerial review.
- **Target Users:** Case Supervisor, Caseworker.
- **Inputs:** Approval request payload (Case ID, Action Type, Dollar Amount, Caseworker Justification).
- **Outputs:** Approval Outcome (`APPROVED`, `REJECTED_WITH_FEEDBACK`), Timestamped Approval Record.
- **Core Business Rules:** Benefit determinations $> \$1,000$, manual eligibility rule overrides, and benefit adjustment restorations $> \$500$ automatically enter the Supervisor Approval Queue and cannot disburse until signed.
- **Dependencies:** Case Management (#9), Task Management (#12), Benefit Calculation (#23).

#### 35. Compliance Management
- **Business Purpose:** Enforces statutory compliance checks, mandatory verification wait periods, language access mandates, and federal reporting standards.
- **Business Benefits:** Mitigates civil rights complaints and federal compliance violations; ensures all citizens receive equitable service.
- **Target Users:** Compliance Officer, System Administrator.
- **Inputs:** Case records, notice delivery timelines, language preference tags, disability accommodation requests.
- **Outputs:** Compliance Scorecard, Flagged Non-Compliance Alerts.
- **Core Business Rules:** All official notices must be rendered in the citizen's preferred declared primary language (e.g., English, Spanish); expedited SNAP cases must be finalized within 7 calendar days.
- **Dependencies:** Correspondence Management (#6), Case Management (#9).

#### 36. Data Archival
- **Business Purpose:** Automated lifecycle engine for transitioning closed, inactive historical cases into cold storage or purge states according to statutory retention rules.
- **Business Benefits:** Optimizes primary operational database performance, reduces database indexing overhead, and enforces privacy retention mandates.
- **Target Users:** Database Administrator, System Administrator.
- **Inputs:** Retention policy parameters (e.g., 7 years post case closure), case inactivity timestamps.
- **Outputs:** Archival batch execution log, purged operational records, cold-storage compressed archive bundles.
- **Core Business Rules:** Cases with active overpayment recoupments or pending legal appeals can never be archived; archived records must be retrievable within 24 hours upon legal subpoena.
- **Dependencies:** Case Management (#9), Payment Management (#25), Audit Trail (#31).

#### 37. Dashboard and Analytics
- **Business Purpose:** Executive, supervisor, and operational analytics dashboard presenting real-time KPIs, charts, and operational metrics.
- **Business Benefits:** Delivers actionable business intelligence on application backlogs, approval rates, budget expenditures, and regional demand trends.
- **Target Users:** Agency Leadership, Regional Directors, Supervisors.
- **Inputs:** Aggregated case records, application intake streams, payment disbursement ledgers.
- **Outputs:** High-performance visual widgets: Caseload Velocity, Average Processing Days, Expenditure vs. Budget, Geographic Need Heatmap.
- **Core Business Rules:** Dashboard queries must execute against Redis caches or dedicated read-replicas to protect transactional OLTP database performance.
- **Dependencies:** Reports (#8), Case Management (#9), Payment Management (#25).

#### 38. Customer Support
- **Business Purpose:** Integrated support ticket and inquiry management system allowing citizens to ask questions and receive assistance from customer service reps.
- **Business Benefits:** Resolves citizen bottlenecks before they escalate into formal grievances; provides recorded customer service interactions.
- **Target Users:** Citizen, Customer Support Agent.
- **Inputs:** Citizen inquiry ticket, category (`LOGIN_ISSUE`, `CARD_NOT_RECEIVED`, `NOTICE_QUESTION`), communication history.
- **Outputs:** Support Ticket Record, internal caseworker notes, resolution message dispatched to citizen.
- **Core Business Rules:** Support tickets must be acknowledged within 4 business hours; agents cannot modify eligibility determinations directly but can escalate tickets to caseworkers.
- **Dependencies:** User Management (#2), Case Management (#9).

---

### 6. Core End-to-End Business Scenarios

#### Scenario 1: New Citizen Application to Benefit Issuance (Happy Path)
```mermaid
sequenceDiagram
    autonumber
    actor Citizen as Citizen (Applicant)
    participant Portal as Citizen Portal (Angular)
    participant AppSvc as Application Intake Svc
    participant VerifSvc as Verification Svc
    participant RulesSvc as Eligibility & Rules Svc
    participant CaseSvc as Case Management Svc
    participant DocSvc as Document & Notice Svc
    participant PaySvc as Benefit & Payment Svc

    Citizen->>Portal: 1. Fills Online Application (SNAP + Medicaid)
    Portal->>AppSvc: 2. POST /api/v1/applications (Household, Income, Expenses)
    AppSvc->>AppSvc: 3. Runs Duplicate Screening (SSN & Demographic)
    AppSvc->>VerifSvc: 4. Triggers Verification (Async Kafka Event)
    VerifSvc-->>AppSvc: 5. Identity & Income Verified (Electronic Match)
    AppSvc->>RulesSvc: 6. Request Eligibility Evaluation
    RulesSvc->>RulesSvc: 7. Evaluates FPL Guidelines & Computes Net Income
    RulesSvc-->>AppSvc: 8. Eligibility Result: APPROVED ($450/mo SNAP, Full Medicaid)
    AppSvc->>CaseSvc: 9. Initialize Master Case Record (Status: ACTIVE)
    CaseSvc->>DocSvc: 10. Generate Official Notice of Action (PDF)
    DocSvc-->>Citizen: 11. Dispatches SMS/Email Notification & Displays Notice
    CaseSvc->>PaySvc: 12. Authorize Monthly Benefit Issuance Schedule
    PaySvc->>PaySvc: 13. Credit Synthetic EBT Ledger Account ($450.00)
    PaySvc-->>Citizen: 14. Funds Available on Scheduled Benefit Date
```

#### Scenario 2: Change of Circumstance (Income Increase Resulting in Benefit Adjustment)
```mermaid
sequenceDiagram
    autonumber
    actor Citizen as Citizen (Beneficiary)
    participant Portal as Citizen Portal
    participant CaseSvc as Case Management Svc
    participant RulesSvc as Eligibility & Rules Svc
    participant PaySvc as Benefit & Payment Svc
    participant DocSvc as Document & Notice Svc

    Citizen->>Portal: 1. Reports Life Change: New Job ($1,200/mo $\to$ $1,800/mo)
    Portal->>CaseSvc: 2. Submit Change Report with Paystub Upload
    CaseSvc->>RulesSvc: 3. Recalculate Benefit with Updated Income
    RulesSvc->>RulesSvc: 4. Re-evaluates Net Income Allotment Formula
    RulesSvc-->>CaseSvc: 5. Adjusted SNAP Allotment: Reduced from $450 to $280/mo
    CaseSvc->>DocSvc: 6. Generate 10-Day Advance Notice of Benefit Reduction
    DocSvc-->>Citizen: 7. Notice Sent with Appeal Rights Information
    CaseSvc->>PaySvc: 8. Update Future Monthly Disbursement Schedule to $280/mo
```

#### Scenario 3: Adverse Action Appeal & Fair Hearing Process
```mermaid
sequenceDiagram
    autonumber
    actor Citizen as Citizen (Appellant)
    participant Portal as Citizen Portal
    participant CaseSvc as Case Management Svc
    participant AppSvc as Appeals & Grievances
    actor Judge as Appeals Hearing Officer

    Citizen->>Portal: 1. Citizen Disagrees with Benefit Reduction & Requests Appeal
    Portal->>AppSvc: 2. File Appeal Dossier (Requests Aid Paid Pending)
    AppSvc->>CaseSvc: 3. Lock Benefit Allotment at Prior Rate ($450/mo) Pending Hearing
    Judge->>AppSvc: 4. Schedule Administrative Fair Hearing
    Judge->>AppSvc: 5. Conducts Hearing & Reviews Snapshot of Case Data
    Judge->>AppSvc: 6. Enters Final Ruling (e.g., Uphold Agency Decision)
    AppSvc->>CaseSvc: 7. Apply Verdict: Enact Reduction to $280/mo
    AppSvc->>CaseSvc: 8. Identify 1-Month Overpayment ($170) During Pending Period
    CaseSvc->>CaseSvc: 9. Initiate Automated Recoupment Plan (10% Monthly Reduction)
```
