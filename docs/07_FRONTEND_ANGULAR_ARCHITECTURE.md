# Integrated Social Health (ISH) Benefits Management System
## Document 07: Frontend Angular Architecture & UI Specifications

---

### 1. Frontend Architectural Philosophy

The ISH Benefits Management frontend is built on **Angular 17+**, leveraging modern architectural principles:

- **Standalone Components & Signals:** Eliminates bloated NgModules; utilizes Angular Signals for fine-grained, zone-less-friendly reactive state management.
- **Micro-Frontend / Feature-Sliced Modularity:** Features are isolated into self-contained domains with strict boundaries between `core/`, `shared/`, and `features/`.
- **Accessibility (WCAG 2.1 AA Compliance):** As a public assistance platform, the UI must support screen readers, full keyboard navigation, high-contrast modes, and dynamic text scaling.
- **Mobile-First Responsive Layouts:** Citizens predominantly access public benefits portals via smartphones; caseworker dashboards are optimized for multi-monitor desktop environments.

---

### 2. Project Directory Structure

```text
src/app/
├── core/                           # Singleton services, global state, guards, interceptors
│   ├── auth/                       # AuthService, TokenStorageService, UserProfileService
│   ├── guards/                     # AuthGuard, RoleGuard, PendingChangesGuard
│   ├── interceptors/               # AuthInterceptor, CorrelationIdInterceptor, ErrorInterceptor, LoadingInterceptor
│   └── services/                   # NotificationService, LoggerService, ConfigService
├── shared/                         # Reusable UI components, pipes, directives
│   ├── components/                 # PageHeader, StatusBadge, ConfirmationModal, PiiMaskPipe
│   ├── ui/                         # Design system primitives (Button, Card, Input, Table, Alert)
│   ├── directives/                 # HasRoleDirective, HasPermissionDirective
│   └── pipes/                      # CurrencyFormatPipe, PhoneFormatPipe, SsnMaskPipe
├── layouts/                        # Shell layouts
│   ├── citizen-layout/             # Citizen navigation header, bottom mobile nav
│   ├── caseworker-layout/          # Staff sidebar, task drawer, quick search bar
│   └── auth-layout/                # Login, registration, password recovery wrapper
└── features/                       # Lazy-loaded business domain modules
    ├── auth/                       # Login, Register, Forgot Password
    ├── citizen-portal/             # Application wizard, My Benefits, EBT card, Change report
    ├── caseworker/                 # Task queue, Case 360 viewer, Interview schedule, Notes
    ├── eligibility/                # Simulation workbench, Rules explanation viewer
    ├── documents/                  # Multi-file drag-and-drop uploader, Document review viewer
    ├── appeals/                    # Appeal filing wizard, Hearing officer dossier
    ├── supervisor/                 # Dual-approval queue, Caseload SLA telemetry
    └── admin/                      # FPL rules editor, User management, Audit trail search
```

---

### 3. Routing & Lazy-Loading Strategy

All domain feature routes are asynchronously loaded via dynamic imports (`loadChildren` and `loadComponent`):

```mermaid
graph TD
    Root["App Root Router"] -->|/auth| AuthFeature["Auth Module (Public)"]
    Root -->|/portal| CitizenFeature["Citizen Portal (Protected: ROLE_CITIZEN)"]
    Root -->|/caseworker| CaseFeature["Caseworker Workspace (Protected: ROLE_CASEWORKER)"]
    Root -->|/supervisor| SuperFeature["Supervisor Console (Protected: ROLE_SUPERVISOR)"]
    Root -->|/admin| AdminFeature["Admin / Policy Workbench (Protected: ROLE_ADMIN)"]
```

#### Route Guard Architecture:
1. **`AuthGuard` (`canActivate`):** Verifies that a valid JWT exists in memory and is not expired; redirects unauthenticated users to `/auth/login` with a `returnUrl` query parameter.
2. **`RoleGuard` (`canActivate`):** Validates that the active user profile contains at least one of the roles declared in the route's `data: { roles: ['ROLE_CASEWORKER', 'ROLE_SUPERVISOR'] }`.
3. **`PendingChangesGuard` (`canDeactivate`):** Warns applicants who have unsaved data in the multi-step intake wizard before they accidentally navigate away: *"You have unsaved changes in your application. Are you sure you want to leave?"*

---

### 4. HTTP Interceptor Pipeline

Every outgoing HTTP request and incoming response passes through an ordered pipeline of Angular functional interceptors:

```mermaid
flowchart LR
    Request["HTTP Request"] --> Interceptor1["1. CorrelationIdInterceptor\n(Attaches UUID X-Correlation-Id)"]
    Interceptor1 --> Interceptor2["2. AuthInterceptor\n(Attaches Bearer JWT)"]
    Interceptor2 --> Interceptor3["3. LoadingInterceptor\n(Triggers Progress Spinner)"]
    Interceptor3 --> Network["API Gateway (Port 8080)"]
    
    Network --> Response["HTTP Response"]
    Response --> Interceptor4["4. ErrorInterceptor\n(Handles 401 Refresh, RFC 7807 Toasts)"]
    Interceptor4 --> UI["Component State / Signals"]
```

#### The 401 Auto-Refresh Mechanism:
When an API call returns `401 Unauthorized` due to access token expiration, the `AuthInterceptor`:
1. Pauses all incoming API calls using an RxJS `BehaviorSubject`.
2. Calls `/api/v1/auth/refresh` using the secure refresh cookie.
3. Upon receiving a fresh access token, updates the token store and replays all queued requests seamlessly without disrupting the citizen's form entry.

---

### 5. Multi-Step Reactive Forms Architecture: The Application Intake Wizard

The Citizen Application Intake is modeled as a resilient, multi-step **Reactive Form Wizard**:

```mermaid
flowchart LR
    S1["Step 1:\nDemographics &\nProgram Selection"] --> S2["Step 2:\nHousehold\nComposition"]
    S2 --> S3["Step 3:\nIncome &\nEmployment"]
    S3 --> S4["Step 4:\nAssets &\nShelter Expenses"]
    S4 --> S5["Step 5:\nDocument\nUpload"]
    S5 --> S6["Step 6:\nReview &\nElectronic Signature"]
```

#### State Preservation & Validation Strategy:
- **Local Draft Persistence:** Each completed step saves a snapshot to browser `sessionStorage` and asynchronously auto-saves a draft payload to the backend every 30 seconds (`status: 'DRAFT'`).
- **Dynamic FormArrays:** Household members and income sources utilize nested `FormArray` instances, allowing users to dynamically add, remove, and validate multiple jobs, family members, or vehicles.
- **Cross-Field Custom Validators:**
  - `incomeRequiredIfEmployedValidator`: Ensures wage amounts are entered if employment status is marked as "Employed".
  - `expenseSanityValidator`: Flags warnings if shelter costs exceed 80% of reported gross monthly income.
  - `ssnChecksumValidator`: Validates synthetic SSN structural rules.

---

### 6. Role-Based Dashboard Blueprint

#### A. Citizen Portal Dashboard (`/portal/home`)
- **Active Benefit Summary Cards:**
  - Card 1: **SNAP Nutritional Assistance** — Status: `ACTIVE`, Current Month Allotment: `$450.00`, Next Issuance Date: `Dec 01, 2026`.
  - Card 2: **Medicaid Healthcare** — Status: `ACTIVE`, Managed Care Plan: `HealthFirst Shield`, Renewal Due: `Oct 31, 2027`.
- **Synthetic EBT Card Widget:** Displays interactive digital card with masked card number (`**** 8901`), current available food balance, and quick transaction ledger.
- **Action Quick Links:** "Report a Life Change", "Upload Verification Document", "View Official Notices", "File an Appeal".
- **Pending Tasks Alert:** Prompts citizen if an interview is scheduled or documents are requested.

#### B. Caseworker Operational Workspace (`/caseworker/tasks`)
- **Workload Queue Table:** Filterable by priority (`URGENT`, `HIGH`, `MEDIUM`), program, and statutory deadline timer (color-coded red if $< 48$ hours remaining).
- **Master Case 360 Viewer:**
  - Tab 1: **Household Graph & Demographics**
  - Tab 2: **Electronic Verification Results (SSA, Wage Clearinghouse)**
  - Tab 3: **Eligibility Engine Calculation Trace**
  - Tab 4: **Case Notes & Caseworker Narrative Timeline**
  - Tab 5: **Document Repository & PDF Viewer**
  - Tab 6: **Benefit Issuance & Payment Ledger History**
- **Action Toolbar:** "Schedule Interview", "Simulate Rule Outcome", "Request Supervisor Override", "Issue Notice of Action".

#### C. Supervisor Oversight Console (`/supervisor/approvals`)
- **Dual-Approval Queue:** Lists all high-dollar benefit authorizations ($> \$1,000$), manual eligibility overrides, and retroactive adjustments pending managerial sign-off.
- **Caseload SLA Telemetry:** Interactive charts displaying team case velocity, pending application counts, and processing days vs. the 30-day statutory threshold.
- **Workload Reassignment Modal:** Allows instantaneous batch reassignment of cases from out-of-office workers to active caseworkers.

#### D. Policy & Rules Workbench (`/admin/rules`)
- **Annual FPL Matrix Editor:** Tabular editor to modify Federal Poverty Guidelines by household size, with instant "Impact Simulation" calculating projected caseload changes.
- **Standard Deduction & Asset Ceiling Tables:** Configurable numeric inputs with versioning history and activation dates.
- **Template Correspondence Editor:** Rich-text notice template editor with dynamic parameter tags (`{{applicant_name}}`, {{allotment_amount}}`).
