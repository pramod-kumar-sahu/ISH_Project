# Integrated Social Health (ISH) Benefits Management System
## Master Architecture & Specification Repository

---

### 1. Document Index & Navigation

This documentation suite establishes the enterprise engineering foundation for the **Integrated Social Health (ISH) Benefits Management System**.

| Document | Title | Focus Areas |
| :---: | :--- | :--- |
| **[01](file:///C:/ISH%20PROJECT/docs/01_PROJECT_OVERVIEW.md)** | **[Project Overview & Executive Summary](file:///C:/ISH%20PROJECT/docs/01_PROJECT_OVERVIEW.md)** | Executive vision, public assistance programs (Medicaid, SNAP, TANF), stakeholders, technology stack, scope boundaries. |
| **[02](file:///C:/ISH%20PROJECT/docs/02_BUSINESS_REQUIREMENTS_DOCUMENT.md)** | **[Business Requirements Document (BRD)](file:///C:/ISH%20PROJECT/docs/02_BUSINESS_REQUIREMENTS_DOCUMENT.md)** | Non-functional requirements, detailed 38-module catalogue, real-world business scenarios, core eligibility rules. |
| **[03](file:///C:/ISH%20PROJECT/docs/03_MICROSERVICES_AND_SYSTEM_ARCHITECTURE.md)** | **[Microservices & System Architecture](file:///C:/ISH%20PROJECT/docs/03_MICROSERVICES_AND_SYSTEM_ARCHITECTURE.md)** | Service boundaries, port allocation, Kafka event-driven choreography, distributed Sagas, Redis caching, observability. |
| **[04](file:///C:/ISH%20PROJECT/docs/04_DATABASE_DESIGN_AND_ERD.md)** | **[Database Design & Entity Relationships](file:///C:/ISH%20PROJECT/docs/04_DATABASE_DESIGN_AND_ERD.md)** | Database-per-service pattern, DDL schemas for all 8 microservices, MongoDB vs. MySQL evaluation, Mermaid ERDs. |
| **[05](file:///C:/ISH%20PROJECT/docs/05_REST_API_AND_KAFKA_SPECIFICATION.md)** | **[REST API & Kafka Specifications](file:///C:/ISH%20PROJECT/docs/05_REST_API_AND_KAFKA_SPECIFICATION.md)** | RFC 7807 error model, endpoint catalogs across services, Kafka event envelope, payload schemas. |
| **[06](file:///C:/ISH%20PROJECT/docs/06_SECURITY_AND_RBAC_ARCHITECTURE.md)** | **[Security, Auth & RBAC Architecture](file:///C:/ISH%20PROJECT/docs/06_SECURITY_AND_RBAC_ARCHITECTURE.md)** | JWT token lifecycle, Redis blocklist, RBAC matrix across 38 modules, AES-256 field encryption, immutable audit logs. |
| **[07](file:///C:/ISH%20PROJECT/docs/07_FRONTEND_ANGULAR_ARCHITECTURE.md)** | **[Frontend Angular Architecture](file:///C:/ISH%20PROJECT/docs/07_FRONTEND_ANGULAR_ARCHITECTURE.md)** | Angular 17+ standalone components, route guards, HTTP interceptor pipeline, multi-step intake wizard, role dashboards. |
| **[08](file:///C:/ISH%20PROJECT/docs/08_AGILE_ROADMAP_AND_IMPLEMENTATION_PLAN.md)** | **[Agile Roadmap & Sprint Backlog](file:///C:/ISH%20PROJECT/docs/08_AGILE_ROADMAP_AND_IMPLEMENTATION_PLAN.md)** | Phased dependency sequence, Sprints 1 to 10 user stories with Gherkin criteria, strict test execution mandate. |
| **[09](file:///C:/ISH%20PROJECT/docs/09_JAVA_BACKEND_INTERVIEW_GUIDE.md)** | **[Java Backend Interview Preparation Guide](file:///C:/ISH%20PROJECT/docs/09_JAVA_BACKEND_INTERVIEW_GUIDE.md)** | 10 in-depth architectural and coding interview questions with model answers connecting technical concepts to ISH domain challenges. |
| **[10](file:///C:/ISH%20PROJECT/docs/10_TECHNICAL_REVIEW_AND_ARCHITECTURE_AUDIT.md)** | **[Technical Review & Architecture Audit](file:///C:/ISH%20PROJECT/docs/10_TECHNICAL_REVIEW_AND_ARCHITECTURE_AUDIT.md)** | 12-point architectural audit findings, corrected gaps, final module dependency matrix, Sprint 0 backlog, and module 1 acceptance criteria. |

---

### 2. High-Level System Architecture Summary

```mermaid
graph TD
    Client["Angular 17+ Client App\n(Citizen Portal, Caseworker UI, Supervisor Console)"]
    Gateway["Spring Cloud API Gateway (Port 8080)\n[Route Forwarding, JWT Validation, Rate Limiting]"]
    
    subgraph Microservices ["Microservices Mesh (Spring Boot 3.x / Java 17)"]
        S1["auth-user-service (8081)"]
        S2["application-intake-service (8082)"]
        S3["verification-integration-service (8083)"]
        S4["eligibility-rules-service (8084)"]
        S5["case-management-service (8085)"]
        S6["benefit-payment-service (8086)"]
        S7["document-correspondence-service (8087)"]
        S8["reporting-analytics-service (8088)"]
    end
    
    Kafka["Apache Kafka 3.x Event Broker\n(Event Choreography & Distributed Sagas)"]
    Redis["Redis 7.x In-Memory Cache\n(FPL Rules, Token Blocklist, Dashboard Cache)"]
    DBs[("MySQL 8.0 Databases\n(Dedicated Schema per Microservice)")]

    Client --> Gateway
    Gateway --> Microservices
    Microservices <--> Kafka
    Microservices <--> Redis
    Microservices <--> DBs
```

---

### 3. Strict Development Invariant
> No application code or scaffolding is generated until explicit user sign-off and approval on this planning phase is granted.
