# Integrated Social Health (ISH) Benefits Management System
## Document 11: Enterprise Coding Conventions & Engineering Standards

---

### 1. Architectural Integrity & Layering Rules

All microservices adhere to strict clean architecture boundaries:

```mermaid
graph TD
    Client["Client / HTTP Request"] --> Controller["Controller Layer (@RestController)"]
    Controller --> DTOValidation["Request DTO Validation (@Valid)"]
    DTOValidation --> Service["Service Interface Layer (@Service)"]
    Service --> ServiceImpl["Service Implementation"]
    ServiceImpl --> Repo["Repository Layer (@Repository)"]
    Repo --> DB[("MySQL Relational Database")]
    
    ServiceImpl --> Mapper["Entity-DTO Mapper (MapStruct / Manual DTO)"]
    Mapper --> Controller
```

#### Layering Commandments:
1. **No Business Logic in Controllers:** Controllers are purely HTTP translation layers. They validate incoming DTOs, invoke service methods, and return typed `ResponseEntity<T>` envelopes.
2. **Never Expose JPA Entities in REST Contracts:** Database entities (`@Entity`) must NEVER be accepted as request bodies or returned in responses. All external data transfer uses strongly typed DTOs (`*Request`, `*Response`) to prevent lazy loading exceptions, unintentional entity state leaks, and mass-assignment security vulnerabilities.
3. **Constructor-Based Dependency Injection:** Field injection (`@Autowired`) is strictly banned. All classes use constructor injection via Lombok `@RequiredArgsConstructor(onConstructor_ = {@Autowired})` or explicit private final constructors to guarantee immutability and ease unit testing.
4. **Authoritative Backend Eligibility:** Calculation formulas, FPL evaluations, and eligibility determinations must never execute on the client. The frontend collects and displays; the backend certifies.

---

### 2. Package Organization & Naming Conventions

Every microservice implements the standardized package hierarchy under `com.ish.<module>`:

```text
com.ish.<module>/
├── config/                 # Spring @Configuration classes (Security, Kafka, Redis, OpenAPI)
├── controller/             # REST @RestController entrypoints
├── service/                # Business service interfaces
│   └── impl/               # Service implementation classes (*ServiceImpl)
├── repository/             # Spring Data JPA interfaces (*Repository)
├── entity/                 # Hibernate relational entities (*Entity or POJO)
├── dto/                    # Data Transfer Objects
│   ├── request/            # Inbound payloads (*Request)
│   └── response/           # Outbound envelopes (*Response)
├── mapper/                 # DTO <-> Entity transformation mappers
├── exception/              # Module-specific business exceptions
├── event/                  # Kafka event producers, consumers, and listeners
└── util/                   # Pure stateless helper utilities
```

---

### 3. Naming Conventions Reference Table

| Artifact Type | Convention | Example |
| :--- | :--- | :--- |
| **Relational Entity** | Singular PascalCase | `Application.java`, `HouseholdMember.java` |
| **Inbound Request DTO**| `<Verb><Noun>Request` | `CreateApplicationRequest.java`, `VerifyIncomeRequest.java` |
| **Outbound Response DTO**| `<Noun>Response` | `ApplicationSummaryResponse.java`, `EbtBalanceResponse.java` |
| **Domain Event** | `<Entity><ActionInPastTense>Event` | `ApplicationSubmittedEvent.java`, `BenefitDisbursedEvent.java` |
| **JPA Repository** | `<Entity>Repository` | `ApplicationRepository.java` |
| **Service Interface** | `<Domain>Service` | `EligibilityService.java` |
| **Service Implementation**| `<Domain>ServiceImpl` | `EligibilityServiceImpl.java` |
| **REST Controller** | `<Entity>Controller` | `ApplicationController.java` |
| **Custom Exception** | `<Reason>Exception` | `InvalidIncomeException.java`, `DuplicateSsnException.java` |
| **Kafka Topic** | `ish.<domain>.<entity>.<action>.v1`| `ish.app.application.submitted.v1` |
| **Dead Letter Topic** | `<BaseTopic>.DLQ` | `ish.app.application.submitted.v1.DLQ` |

---

### 4. Logging & Distributed Tracing Standards

1. **Structured Logging with SLF4J:** Use Lombok `@Slf4j`. Never use `System.out.println` or `e.printStackTrace()`.
2. **Correlation ID Tracking:** Every log statement automatically inherits `%X{correlationId}` from MDC.
3. **PII Redaction Mandate:** Unmasked synthetic SSNs, bank details, and plain passwords must NEVER appear in log files. Format synthetic SSNs as `***-**-1234` when logging.

---

### 5. Angular 17+ Frontend Engineering Conventions

1. **Standalone Components:** All UI components, pipes, and directives must declare `standalone: true`. NgModules are deprecated.
2. **Signals & Reactive State:** Utilize Angular Signals (`signal()`, `computed()`, `effect()`) for component state management.
3. **Kebab-Case File Naming:** File names must strictly follow the format: `<feature-name>.<type>.ts`, e.g., `application-wizard.component.ts`, `auth.interceptor.ts`.
4. **Typed Reactive Forms:** Every form control must be strictly typed using `FormGroup`, `FormControl<T>`, and `FormArray`.
