# Integrated Social Health (ISH) Benefits Management System
## Document 01: Project Overview & Executive Summary

---

### 1. Executive Summary

The **Integrated Social Health (ISH) Benefits Management System** is a next-generation, enterprise-grade public assistance platform designed to simulate modern state and national health and human services operations. In real-world government administrations (such as US State Health & Human Services, Medicaid, SNAP, TANF, and UK/EU social safety nets), benefits platforms manage billions of dollars in assistance, protect vulnerable populations, and process massive volumes of applications while complying with strict federal and state legislative mandates.

This project delivers a comprehensive, realistic architectural blueprint and implementation demonstrating how modern enterprise technologies—**Java 17, Spring Boot Microservices, Apache Kafka, MySQL, Redis, Docker, and Angular 17+**—converge to solve complex, high-reliability social safety net workflows.

> [!IMPORTANT]
> **Portfolio & Learning Project Disclaimer:**  
> This system is an educational and portfolio reference implementation modeled after real-world health and human services platforms (such as Curam, state eligibility engines, and automated benefit disbursement platforms). It is **not** a production government system. **All applicant data, Social Security Numbers (SSNs), financial records, addresses, and agency interactions are 100% synthetic.** Real citizen information is strictly prohibited.

---

### 2. Core Business Objectives

The primary business goal of ISH is to transition from legacy, paper-laden, slow social assistance administration to an **automated, citizen-centric, transparent, and auditable digital platform**.

```mermaid
flowchart LR
    A["Citizen / Applicant"] -->|"1. Online Intake"| B["ISH Citizen Portal"]
    B -->|"2. Automated Verification"| C["Eligibility Engine"]
    C -->|"3. Caseworker Review"| D["Case Management"]
    D -->|"4. Program Approval"| E["Benefit Issuance"]
    E -->|"5. EBT / Direct Deposit"| F["Payment Disbursement"]
    D -->|"6. Lifecycle Events"| G["Renewal & Change Reporting"]
```

#### Strategic Value Pillars:
1. **No Wrong Door Intake:** Citizens can apply online 24/7 through a unified portal across multiple programs (e.g., Medical Assistance, Food Assistance/SNAP, Cash Assistance/TANF) with a single application.
2. **First-Time Right Eligibility:** Automated business rule execution eliminates human calculation errors and enforces consistent, unbiased policy determination.
3. **Fraud Prevention & Integrity:** Pre-intake duplicate application detection, asset thresholds, synthetic clearinghouse verifications, and automated anomaly flagging safeguard public resources.
4. **Timely Benefit Issuance:** Synchronous calculation coupled with asynchronous, event-driven payment ledger processing ensures benefits are disbursed precisely on scheduled payment dates.
5. **Full Auditability & Compliance:** Every single action, state transition, rule evaluation, and user login is immutably logged for federal audit compliance and appeals hearings.

---

### 3. Program Domains Covered

The platform models three primary social assistance program streams commonly seen in enterprise public sector health and human services:

| Program Code | Program Name | Primary Eligibility Criteria | Benefit Type |
| :--- | :--- | :--- | :--- |
| **ISH-MED** | **Social Health Coverage (Medicaid / CHIP equivalent)** | Modified Adjusted Gross Income (MAGI) $\le 138\%$ of Federal Poverty Level (FPL); categorical qualification (children, pregnant individuals, low-income adults). | Healthcare coverage ID issuance, managed care enrollment. |
| **ISH-SNAP** | **Nutritional Assistance (SNAP / Food Assistance equivalent)** | Gross monthly income $\le 130\%$ FPL, net income $\le 100\%$ FPL, liquid assets below statutory limit (\$2,750 or \$4,250 for elderly/disabled). | Monthly Electronic Benefit Transfer (EBT) card ledger credit. |
| **ISH-TANF** | **Temporary Family Support (TANF / Cash Assistance equivalent)** | Low-income families with dependent children, strict asset limits, cooperation with child support enforcement and work engagement programs. | Direct deposit / cash benefit warrant disbursement. |

---

### 4. Enterprise Stakeholders & Personas

The system supports diverse internal and external user roles, each with strict role-based access controls (RBAC):

```mermaid
mindmap
  root((ISH Platform))
    External Users
      Applicant / Citizen
      Authorized Representative
    Internal Operations
      Intake Specialist
      Eligibility Caseworker
      Case Supervisor
      Appeals Hearing Officer
      QA Auditor
    System & Governance
      System Administrator
      Policy & Rules Manager
      Financial Controller
      Security Officer
```

1. **Applicant / Citizen:** Registers an account, completes multi-page dynamic benefit applications, uploads verification documents, tracks application milestones, reports life changes, submits appeals, and manages payment preferences.
2. **Eligibility Caseworker:** Reviews pending verification tasks, inspects third-party integration mismatches, conducts applicant interviews, overrides automated rule suggestions when justified, and issues approvals/denials.
3. **Case Supervisor:** Reviews high-dollar benefit authorizations, audits contested denials, reassigns caseloads, and monitors unit SLA compliance.
4. **Appeals Officer:** Manages fair hearing requests, reviews historical case snapshots at the time of decision, and issues legally binding appeal determinations.
5. **Quality Assurance (QA) Auditor:** Conducts randomized case sampling, verifies rule calculation fidelity, and logs audit findings to ensure federal error-rate benchmarks are satisfied.
6. **Policy & Rules Administrator:** Configures yearly Federal Poverty Level (FPL) thresholds, standard deduction tables, program rules, and notice correspondence templates without requiring application redeployment.
7. **Financial Reconciliation Officer:** Manages batch payment schedules, monitors EBT settlement files, tracks overpayments, and oversees benefit recovery repayment plans.
8. **System Administrator & Security Officer:** Manages staff accounts, security policies, token revocation, RBAC role definitions, and system health telemetry.

---

### 5. Architectural Philosophy

The ISH platform adheres to modern enterprise distributed system standards:

- **Domain-Driven Design (DDD):** 38 functional business areas are cleanly partitioned into **8 cohesive microservices** around bounded business contexts rather than an unmanageable sprawl of tiny services.
- **Database-per-Service:** Each microservice strictly owns its operational schema in MySQL. Cross-service data access occurs exclusively through versioned REST APIs or asynchronous Kafka events.
- **Event-Driven Choreography & Orchestration:** Critical state changes (e.g., `ApplicationSubmittedEvent`, `EligibilityCalculatedEvent`, `BenefitAuthorizedEvent`) trigger decoupled asynchronous workflows via **Apache Kafka**.
- **Distributed Resilience:** Circuit breakers (Resilience4j), dead-letter queues (DLQ), idempotent consumers, and retry policies ensure that failure in an external verification or notification service never cascades into intake downtime.
- **High-Performance Caching:** Redis caches read-heavy reference tables (FPL thresholds, rule definitions, system codes) and active session tokens.

---

### 6. High-Level Technology Blueprint

```mermaid
graph TD
    Client["Angular 17+ Single Page Application\n(TypeScript, Reactive Forms, PrimeNG/Tailwind)"]
    Gateway["Spring Cloud API Gateway\n(Port 8080 - JWT Auth, Rate Limiting, Route Forwarding)"]
    
    subgraph Microservices ["Spring Boot 3.x / Java 17 Microservices Engine"]
        AuthSvc["Auth & Security Service\n(Port 8081)"]
        AppSvc["Application Intake Service\n(Port 8082)"]
        VerifSvc["Verification Integration Service\n(Port 8083)"]
        RulesSvc["Eligibility & Rules Engine\n(Port 8084)"]
        CaseSvc["Case Management Service\n(Port 8085)"]
        PaymentSvc["Benefit & Payment Service\n(Port 8086)"]
        DocSvc["Document & Correspondence Service\n(Port 8087)"]
        ReportSvc["Reporting & Analytics Service\n(Port 8088)"]
    end
    
    Broker["Apache Kafka Messaging Cluster\n(Application & Lifecycle Events)"]
    Cache["Redis In-Memory Cache\n(Rule Cache & Token Revocation)"]
    Database[("MySQL 8.0 Databases\n(Dedicated Schema per Microservice)")]

    Client --> Gateway
    Gateway --> AuthSvc
    Gateway --> AppSvc
    Gateway --> VerifSvc
    Gateway --> RulesSvc
    Gateway --> CaseSvc
    Gateway --> PaymentSvc
    Gateway --> DocSvc
    Gateway --> ReportSvc

    Microservices <--> Broker
    Microservices <--> Cache
    Microservices <--> Database
```

---

### 7. Scope Boundaries: In-Scope vs. Out-of-Scope

#### In-Scope:
- Full lifecycle implementation of 38 business functional modules grouped into 8 microservices.
- Citizen registration, dynamic multi-section application intake, household relationship modeling, and duplicate detection.
- Deterministic rules engine evaluating Medicaid, SNAP, and TANF program policies against Federal Poverty Guidelines.
- Automated generation of tasks, appointments, notices, and payment ledger records.
- Kafka-driven distributed event communication with idempotency and DLQ handling.
- Angular 17+ frontend with role-specific dashboards, reactive forms, guards, interceptors, and client-side validation.
- Spring Security with JWT authentication, RBAC, password encryption, and comprehensive audit trails.
- End-to-end unit, integration, and contract tests utilizing JUnit 5, Mockito, and Testcontainers.

#### Out-of-Scope (Synthetic or Simulated for Realistic Portfolios):
- Direct network connectivity to actual federal hubs (e.g., US Federal Data Services Hub, real IRS/SSA interfaces) — *simulated via realistic synthetic integration stubs with configurable latency and error codes*.
- Physical issuance of magnetic plastic EBT cards — *modeled as digital ledger balances, card activation APIs, and transaction ledgers*.
- Real citizen personally identifiable information (PII) — *100% synthetic mock datasets will be generated*.
