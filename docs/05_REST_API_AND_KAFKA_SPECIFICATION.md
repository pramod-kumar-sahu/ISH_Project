# Integrated Social Health (ISH) Benefits Management System
## Document 05: REST API & Kafka Event Specifications

---

### 1. REST API Design Standards

The ISH platform adheres to strict RESTful API guidelines across all microservices:

1. **Uniform Resource Identifiers (URIs):**
   - Plural nouns for resource collections: `/api/v1/applications`, `/api/v1/cases`, `/api/v1/payments`.
   - Sub-resources model containment: `/api/v1/applications/{appId}/household-members`.
2. **HTTP Verb Semantics:**
   - `GET`: Read operations (safe & idempotent).
   - `POST`: Resource creation or non-idempotent business actions (`/evaluate`, `/approve`).
   - `PUT`: Complete resource replacement (idempotent).
   - `PATCH`: Partial state updates.
   - `DELETE`: Logical deactivation or removal.
3. **HTTP Status Codes:**
   - `200 OK`: Successful read or update.
   - `201 Created`: Successful creation (with `Location` header).
   - `204 No Content`: Successful deletion or action with no return body.
   - `400 Bad Request`: Validation failure or malformed payload.
   - `401 Unauthorized`: Missing or invalid JWT token.
   - `403 Forbidden`: Authenticated user lacks required RBAC role.
   - `404 Not Found`: Resource does not exist.
   - `409 Conflict`: Business rule violation or optimistic lock conflict.
   - `422 Unprocessable Entity`: Syntactically correct JSON that violates business domain constraints.
   - `500 Internal Server Error`: Unhandled server exception.

---

### 2. Standardized Error Response Model (RFC 7807)

All microservices return a consistent error payload defined by RFC 7807 *Problem Details for HTTP APIs*:

```json
{
  "type": "https://api.ish-benefits.gov/errors/validation-failed",
  "title": "Validation Failed",
  "status": 400,
  "detail": "Income declaration contains 2 invalid fields.",
  "instance": "/api/v1/applications/APP-2026-98124/incomes",
  "timestamp": "2026-11-18T17:50:12.450Z",
  "correlationId": "f7d3e91b-8c42-4f1b-b72e-3c21a4805e22",
  "fieldErrors": [
    {
      "field": "grossAmount",
      "rejectedValue": -150.00,
      "message": "Gross amount cannot be negative"
    },
    {
      "field": "frequency",
      "rejectedValue": "BI_ANNUAL",
      "message": "Frequency must be one of: WEEKLY, BI_WEEKLY, MONTHLY, ANNUAL"
    }
  ]
}
```

---

### 3. Pagination, Sorting & Filtering Standards

All list endpoints support Spring Data standard query parameters:
- `page`: 0-indexed page number (default: `0`).
- `size`: Items per page (default: `20`, max: `100`).
- `sort`: Field and direction, e.g., `sort=createdAt,desc`.

Response envelope for paginated collections:
```json
{
  "content": [ /* Array of records */ ],
  "pageNumber": 0,
  "pageSize": 20,
  "totalElements": 1420,
  "totalPages": 71,
  "last": false
}
```

---

### 4. Core Microservice API Endpoints Catalogue

#### A. `auth-user-service` (Port 8081)
- `POST /api/v1/auth/login`: Authenticate with username/password, returns JWT access token + refresh token.
- `POST /api/v1/auth/refresh`: Exchange valid refresh token for a fresh access token.
- `POST /api/v1/auth/logout`: Revoke active token (adds JTI to Redis blocklist).
- `GET /api/v1/users/me`: Returns profile and RBAC permissions of the authenticated user.
- `GET /api/v1/users`: [Admin] Paginated list of staff and citizen users.
- `POST /api/v1/users`: [Admin] Provision new staff user (Caseworker, Supervisor).
- `PUT /api/v1/users/{id}/roles`: [Admin] Assign or update RBAC roles for a user.
- `GET /api/v1/audit/logs`: [Security] Search immutable audit records with filters (actor, date range, action).

#### B. `application-intake-service` (Port 8082)
- `POST /api/v1/applications`: Initiate new benefit application (returns `applicationNumber`).
- `GET /api/v1/applications/{appNumber}`: Retrieve full application details.
- `GET /api/v1/applications/status/{appNumber}`: Public/lightweight status milestone tracker.
- `POST /api/v1/applications/{appNumber}/household-members`: Add household member to application.
- `POST /api/v1/applications/{appNumber}/incomes`: Declare income line item for a member.
- `POST /api/v1/applications/{appNumber}/assets`: Declare liquid asset for a member.
- `POST /api/v1/applications/{appNumber}/expenses`: Declare shelter/utility expense.
- `POST /api/v1/applications/{appNumber}/submit`: Final signature & submit (triggers Kafka event).
- `POST /api/v1/change-reports`: Citizen reports life circumstance change (income, address).
- `POST /api/v1/support/tickets`: Create customer support inquiry ticket.

#### C. `verification-integration-service` (Port 8083)
- `POST /api/v1/verifications/trigger`: Trigger automated electronic verification for an application.
- `GET /api/v1/verifications/application/{appId}`: Retrieve identity, wage, and asset verification report.
- `POST /api/v1/verifications/{id}/override`: Caseworker records verification override with justification.

#### D. `eligibility-rules-service` (Port 8084)
- `POST /api/v1/eligibility/evaluate`: Synchronously evaluate program rules against application data.
- `GET /api/v1/rules/fpl`: Retrieve active Federal Poverty Level guidelines table.
- `POST /api/v1/rules/fpl`: [Policy Admin] Update FPL table parameters (evicts Redis cache).
- `GET /api/v1/rules/configurations`: List all configurable rule parameters.
- `PUT /api/v1/rules/configurations/{ruleKey}`: [Policy Admin] Update statutory rule threshold.

#### E. `case-management-service` (Port 8085)
- `GET /api/v1/cases`: List active cases with search & filter (by caseworker, status, program).
- `GET /api/v1/cases/{caseNumber}`: Retrieve comprehensive Master Case Record.
- `POST /api/v1/cases/{caseNumber}/notes`: Add timestamped caseworker narrative note.
- `GET /api/v1/tasks/my-queue`: Caseworker retrieves personal pending task list.
- `POST /api/v1/tasks/{taskId}/complete`: Mark task complete and trigger next workflow step.
- `POST /api/v1/appointments`: Schedule applicant interview slot.
- `POST /api/v1/appeals`: Citizen files an administrative appeal against an adverse action.
- `POST /api/v1/supervisor-approvals/{id}/action`: Supervisor approves or rejects high-dollar/override action.

#### F. `benefit-payment-service` (Port 8086)
- `GET /api/v1/payments/issuances/case/{caseNumber}`: Benefit disbursement history for a case.
- `GET /api/v1/payments/ebt/{caseNumber}/balance`: Retrieve synthetic EBT ledger card balance.
- `POST /api/v1/payments/ebt/simulate-pos`: Simulate merchant debit transaction against EBT card.
- `POST /api/v1/payments/batch/execute`: Trigger scheduled monthly disbursement batch run.
- `POST /api/v1/payments/recovery-claims`: Establish overpayment recovery repayment plan.
- `POST /api/v1/payments/reconcile`: Upload and reconcile bank clearing response file.

#### G. `document-correspondence-service` (Port 8087)
- `POST /api/v1/documents/upload`: Multi-part document upload (`file`, `category`, `entityId`).
- `GET /api/v1/documents/{documentUuid}/download`: Secure file streaming download.
- `GET /api/v1/notices/case/{caseNumber}`: Retrieve all official notices generated for a case.
- `GET /api/v1/notices/{noticeUuid}/pdf`: Download rendered PDF Notice of Action.

#### H. `reporting-analytics-service` (Port 8088)
- `GET /api/v1/analytics/dashboard`: Real-time KPI summaries for caseworker/supervisor dashboard.
- `GET /api/v1/reports/timeliness`: Statutory 30-day decision timeliness compliance report.
- `GET /api/v1/reports/expenditures`: Programmatic benefit expenditure summaries by county and month.

---

### 5. Kafka Event Message Specification & Standard Envelope

Every event published to the Kafka cluster is wrapped in a standard **Domain Event Envelope**:

```json
{
  "eventId": "e9124a87-34bc-49e0-8112-a7f43b672901",
  "eventType": "APPLICATION_SUBMITTED",
  "aggregateType": "APPLICATION",
  "aggregateId": "APP-2026-98124",
  "timestamp": "2026-11-18T17:45:00.123Z",
  "correlationId": "c8a491e0-76bc-49b8-a6d1-945761a29301",
  "sourceService": "application-intake-service",
  "schemaVersion": "1.0",
  "payload": {
    "applicationId": 98124,
    "applicationNumber": "APP-2026-98124",
    "citizenUserUuid": "u-44012-abc",
    "programsRequested": ["MEDICAID", "SNAP"],
    "householdSize": 3,
    "primaryApplicant": {
      "firstName": "John",
      "lastName": "Doe",
      "ssn": "999-01-1234",
      "dateOfBirth": "1988-06-15"
    },
    "totalStandardizedMonthlyIncome": 1450.00,
    "totalCountableAssets": 850.00,
    "submissionDate": "2026-11-18T17:45:00.123Z"
  }
}
```

#### Event: `ELIGIBILITY_DETERMINED`
```json
{
  "eventId": "a7b32c10-91fc-40e1-b442-990145ef2033",
  "eventType": "ELIGIBILITY_DETERMINED",
  "aggregateType": "ELIGIBILITY",
  "aggregateId": "DET-2026-1004",
  "timestamp": "2026-11-18T17:45:02.800Z",
  "correlationId": "c8a491e0-76bc-49b8-a6d1-945761a29301",
  "sourceService": "eligibility-rules-service",
  "schemaVersion": "1.0",
  "payload": {
    "applicationNumber": "APP-2026-98124",
    "programOutcomes": [
      {
        "program": "SNAP",
        "status": "APPROVED",
        "monthlyAllotment": 450.00,
        "certifiedFrom": "2026-11-01",
        "certifiedTo": "2027-10-31"
      },
      {
        "program": "MEDICAID",
        "status": "APPROVED",
        "monthlyAllotment": 0.00,
        "certifiedFrom": "2026-11-01",
        "certifiedTo": "2027-10-31"
      }
    ]
  }
}
```
