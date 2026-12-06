# Integrated Social Health (ISH) Benefits Management System
## Enterprise Reference Architecture & Public Assistance Platform

[![Java 17](https://img.shields.io/badge/Java-17%20LTS-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.4-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Angular](https://img.shields.io/badge/Angular-17%2B-red.svg)](https://angular.io/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-blue.svg)](https://www.mysql.com/)
[![Kafka](https://img.shields.io/badge/Apache%20Kafka-3.7%20KRaft-black.svg)](https://kafka.apache.org/)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://opensource.org/licenses/Apache-2.0)

---

### 1. Executive Summary

The **Integrated Social Health (ISH) Benefits Management System** is an enterprise-grade platform modeling public social safety net operations (Medicaid / Healthcare, SNAP Food Assistance, and TANF Cash Aid). It demonstrates end-to-end welfare operations: multi-program online citizen intake, automated clearinghouse verifications, deterministic eligibility evaluation against Federal Poverty Level (FPL) guidelines, master case management, and monthly EBT/ACH financial disbursements.

> [!IMPORTANT]
> **Portfolio & Learning Project Disclaimer:**  
> This platform is an educational reference implementation modeled after state and national health and human services platforms (such as Curam and state eligibility engines). **All citizen identities, SSNs, financial records, addresses, and agency communications are 100% synthetic.**

---

### 2. High-Level Architecture

The 38 business functional areas are organized using Domain-Driven Design (DDD) into **8 cohesive microservices** fronted by an API Gateway:

```text
C:\ISH PROJECT/
├── docs/                                   # Complete architecture specifications (11 docs + index)
├── docker/                                 # Local orchestration (MySQL 8, Redis 7, Kafka KRaft)
│   ├── docker-compose.yml
│   └── mysql/init/01-init-databases.sql    # Dedicated schemas for all 8 services
├── ish-backend/                            # Maven multi-module Java 17 backend mesh
│   ├── pom.xml                             # Parent POM (Spring Boot 3.2.4, Spring Cloud 2023.x)
│   ├── ish-common/                         # Reusable internal libraries
│   │   ├── ish-common-dto/                 # RFC 7807 problem details, pagination, exception handler
│   │   ├── ish-common-security/            # JWT validator, AES-256-GCM converter, RBAC helpers
│   │   └── ish-common-events/              # Kafka event envelopes, correlation interceptors
│   ├── api-gateway/                        # Spring Cloud API Gateway (Port 8080)
│   ├── auth-user-service/                  # Identity, RBAC, Admin, Audit (Port 8081)
│   ├── application-intake-service/         # Intake, Household, Duplicates (Port 8082)
│   ├── verification-integration-service/   # Identity SSA, Wage Hub, Asset Registry (Port 8083)
│   ├── eligibility-rules-service/          # Rules Engine, FPL Config, Calculation (Port 8084)
│   ├── case-management-service/            # Master Cases, Tasks, Appointments (Port 8085)
│   ├── benefit-payment-service/            # Issuance, EBT Ledger, Payments (Port 8086)
│   ├── document-correspondence-service/    # Documents, Notices, Notifications (Port 8087)
│   └── reporting-analytics-service/        # Reports, Dashboards, Archival (Port 8088)
├── ish-frontend/                           # Angular 17+ Standalone Single Page Application
└── Jenkinsfile                             # Declarative CI/CD pipeline
```

---

### 3. Local Development Quickstart

#### Prerequisites:
- **Java JDK 17 LTS**
- **Apache Maven 3.9+** (or included `./mvnw` / `mvnw.cmd` wrapper in `ish-backend/`)
- **Node.js 26.x LTS & npm**
- **MySQL 8.0** (local MySQL Server 8.0 or Docker Compose when containerized stack is enabled)

#### Step 1: Configure Environment Variables
Copy `.env.example` to `.env` (never commit `.env`) and set local database/Redis/encryption values.

#### Step 2: Provision Databases (Local MySQL or Docker Compose)
Run [01-init-databases.sql](file:///C:/ISH%20PROJECT/docker/mysql/init/01-init-databases.sql) against local MySQL 8.0, or when Docker Desktop is available:
```bash
cd docker
docker-compose up -d
```
Containerized stack targets:
- **MySQL 8.0:** `localhost:3306` (8 schemas provisioned)
- **Redis 7.2:** `localhost:6379`
- **Apache Kafka 3.7 (KRaft):** `localhost:9092`

#### Step 3: Build & Test Backend (`ish-backend`)
```bash
cd ish-backend
./mvnw clean test
```
*(Or on Windows PowerShell: `.\mvnw.cmd clean test`)*

#### Step 4: Run Foundational Microservice (`auth-user-service`)
```bash
cd auth-user-service
../mvnw spring-boot:run -Dspring-boot.run.profiles=local
```
- Swagger UI Documentation: `http://localhost:8081/swagger-ui.html`
- Health Verification Endpoint: `http://localhost:8081/api/v1/auth/health`

#### Step 5: Build, Test & Run Frontend Angular Application
```bash
cd ../../ish-frontend
npm install
npm run build
npm test -- --watch=false --browsers=ChromeHeadless
npm start
```
- Citizen Portal Web UI: `http://localhost:4200/`

---

### 4. Sprint & Implementation Roadmap

- **Sprint 0:** Foundation & Engineering Enablement *(Complete)*
- **Sprint 1:** Security, Authentication, RBAC & Administration (`auth-user-service`, `api-gateway`) *(Complete — H2 + Live E2E)*
- **Sprint 2:** Application Registration, Intake Data Collection & Duplicate Detection (`application-intake-service`) *(Complete — H2 + Live E2E)*
- **Sprint 3:** External Data Integration & Automated Verifications (`verification-integration-service`) *(Complete — H2 + Live E2E)*
- **Sprint 4:** Policy Configuration, Eligibility Engine & Benefit Calculation (`eligibility-rules-service`) *(Complete — H2 + Live E2E)*
- **Sprint 5:** Master Case Management, Workload Tasks & Appointments (`case-management-service`) *(Complete — H2 + Live E2E)*
- **Sprint 6:** Benefit Issuance, EBT Ledger & Payment Management (`benefit-payment-service`) *(Complete — H2 + Live E2E)*
- **Sprint 7:** Document Management, Notices & Multi-Channel Communications (`document-correspondence-service`) *(Complete — H2 + Live E2E)*
- **Sprint 8:** Change Reporting, Recertifications & Overpayment Recovery *(Complete — H2 + Live E2E)*
- **Sprint 9:** Appeals, Grievances, Quality Assurance & Compliance *(Complete — H2 + Live E2E)*
- **Sprint 10:** Executive Analytics, Reporting, Archival & System Hardening (`reporting-analytics-service`) *(Complete — H2 + Live E2E)*

---

### 5. Architectural & Technical Documentation Library

Full specifications are located in the [docs/](file:///C:/ISH%20PROJECT/docs/README.md) folder:

1. [01. Project Overview & Vision](file:///C:/ISH%20PROJECT/docs/01_PROJECT_OVERVIEW.md)
2. [02. Business Requirements Document (BRD)](file:///C:/ISH%20PROJECT/docs/02_BUSINESS_REQUIREMENTS_DOCUMENT.md)
3. [03. Microservices & System Architecture](file:///C:/ISH%20PROJECT/docs/03_MICROSERVICES_AND_SYSTEM_ARCHITECTURE.md)
4. [04. Database Design & Relational ERDs](file:///C:/ISH%20PROJECT/docs/04_DATABASE_DESIGN_AND_ERD.md)
5. [05. REST API & Kafka Event Specifications](file:///C:/ISH%20PROJECT/docs/05_REST_API_AND_KAFKA_SPECIFICATION.md)
6. [06. Security, Authentication & RBAC Architecture](file:///C:/ISH%20PROJECT/docs/06_SECURITY_AND_RBAC_ARCHITECTURE.md)
7. [07. Frontend Angular Architecture](file:///C:/ISH%20PROJECT/docs/07_FRONTEND_ANGULAR_ARCHITECTURE.md)
8. [08. Agile Roadmap & Sprint Backlog](file:///C:/ISH%20PROJECT/docs/08_AGILE_ROADMAP_AND_IMPLEMENTATION_PLAN.md)
9. [09. Java Backend Interview Preparation Guide](file:///C:/ISH%20PROJECT/docs/09_JAVA_BACKEND_INTERVIEW_GUIDE.md)
10. [10. Technical Review & Architecture Audit](file:///C:/ISH%20PROJECT/docs/10_TECHNICAL_REVIEW_AND_ARCHITECTURE_AUDIT.md)
11. [11. Enterprise Coding Conventions & Standards](file:///C:/ISH%20PROJECT/docs/11_CODING_CONVENTIONS_AND_PACKAGE_STANDARDS.md)
