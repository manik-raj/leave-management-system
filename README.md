# LeaveFlow: Leave Management System

[![CI](https://github.com/manik-raj/leave-management-system/actions/workflows/ci.yml/badge.svg)](https://github.com/manik-raj/leave-management-system/actions/workflows/ci.yml)

LeaveFlow is a full-stack leave management app. Employees apply for leave. Their direct manager approves or rejects it. Balances are kept in an audited ledger, and a scheduled job tops them up every month.

**Stack:**
- **Backend:** Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA, H2, Flyway
- **Frontend:** React 19, TypeScript, Vite, Tailwind CSS v4, TanStack Query
- **Delivery:** Docker Compose, GitHub Actions

| Employee dashboard | Manager dashboard (dark mode) |
|---|---|
| ![Employee dashboard](docs/screenshots/employee-dashboard.png) | ![Manager dashboard](docs/screenshots/manager-dark.png) |
| ![Apply for leave](docs/screenshots/apply-leave.png) | ![Login](docs/screenshots/login.png) |

---

## Features

**Employees**
- Apply for Earned, Casual, Flexi or Sick leave, with a reason. Half days are supported.
- While you fill in the form, a live preview shows how many working days the leave uses. Weekends and public holidays are never deducted.
- Cancel a pending request. To cancel an approved request, you must do it before the leave starts, and your manager must approve the cancellation.
- See your balances, a full history of every balance change, your leave history, notifications and the holiday calendar.
- Change your password. A temporary password must be changed at first login.

**Managers** (a manager is also an employee and has their own manager)
- Approve or reject requests from **direct reports only**. A rejection must include a reason.
- See the team calendar, who is out today, and the team's leave by type.
- Add employees. This generates a username and a one-time temporary password.
- Grant extra leave days, reset a report's password, and promote or demote a report.

**Admin** (the CEO at the root of the org chart)
- Manages anyone, reassigns managers (cycles in the org chart are rejected), and runs or inspects the monthly accrual job.
- An admin's own leave is approved automatically, because they have no manager.

**Automatic:** on the 1st of every month, every active employee gets +1 day of Earned, Casual and Sick leave. Flexi leave is granted by managers only.

### Leave lifecycle

```mermaid
stateDiagram-v2
    [*] --> PENDING: apply (days reserved from balance)
    PENDING --> APPROVED: manager approves
    PENDING --> REJECTED: manager rejects (days refunded)
    PENDING --> CANCELLED: employee withdraws (days refunded)
    APPROVED --> CANCELLATION_PENDING: employee asks to cancel (before start)
    APPROVED --> CANCELLED: admin cancels own leave (no manager)
    CANCELLATION_PENDING --> CANCELLED: manager approves (days refunded)
    CANCELLATION_PENDING --> APPROVED: manager declines
```

Days are deducted when you **apply** and refunded on reject or cancel. This means two pending requests can never use the same days twice. Balances can never go negative: this is checked in the service and again by a database `CHECK` constraint.

---

## Running it

### Option 1: Docker (one command)

```bash
docker compose up --build
```

Open **http://localhost:3000**. nginx serves the React app and forwards `/api` to Spring Boot, so the whole app runs on a single origin. The H2 database is stored in a named volume, so your data survives restarts.

### Option 2: Run locally

Requirements: JDK 21 or newer and Node 22.

```bash
# Terminal 1: API on http://localhost:8080
cd backend
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run

# Terminal 2: UI on http://localhost:5173 (Vite forwards /api to :8080)
cd frontend
npm install
npm run dev
```

| Useful URLs (local) | |
|---|---|
| App | http://localhost:5173 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| H2 console | http://localhost:8080/h2-console (JDBC URL `jdbc:h2:file:./data/lms`, user `sa`, no password) |
| Health | http://localhost:8080/actuator/health |

To reset the demo data, stop the backend and delete `backend/data/`.

### Demo accounts

All demo accounts use the password `Password@123`, except **admin**, whose password is `Admin@123`.

| Username | Role | Reports to | Use it for |
|---|---|---|---|
| `admin` | Admin (CEO) | none | Admin page, accrual job, reassigning managers |
| `priya` | Manager | admin | Approvals for neha, arjun and karan |
| `karan` | Manager | priya | A manager who also has a manager |
| `rahul` | Manager | admin | Second team (sneha, vikram) |
| `neha` | Employee | priya | Employee portal |
| `arjun`, `ananya`, `sneha`, `vikram` | Employee | | |

The login page has an **Employee login** tab and a **Manager login** tab. An employee who signs in through the manager portal gets a 403 error. A manager can switch to their own employee view at any time.

---

## Architecture

```mermaid
flowchart LR
    B[Browser<br/>React SPA] -->|same origin<br/>session cookie + CSRF header| N[nginx / Vite dev proxy]
    N -->|/api/*| S[Spring Boot]
    subgraph S[Spring Boot]
      direction TB
      F[Security filter chain<br/>CSRF · session · role checks<br/>forced password change] --> C[Controllers<br/>DTO validation]
      C --> SV[Services<br/>transactions · business rules]
      SV --> R[Spring Data JPA]
      SV -. events after commit .-> NL[Notification listener]
      J[Scheduled accrual job] --> SV
    end
    R --> DB[(H2<br/>Flyway migrations)]
```

The backend is organised by **feature** rather than by layer. Each package holds its own entity, repository, service, controller and DTOs:

```
backend/src/main/java/com/lms
├── auth/          login, logout, /me, change password
├── employee/      employees, org chart, credential generator
├── leave/         requests, state machine, working-day calculator
├── balance/       balances + transaction ledger, grants
├── holiday/       public holidays
├── notification/  in-app notifications (event-driven)
├── scheduler/     monthly accrual job (idempotent)
├── dashboard/     aggregated read models for the two dashboards
├── security/      user details, access policy, filters, CSRF handler
├── config/        security config, seed data, OpenAPI, clock
└── common/        base entity, error handling, paging
```

```
frontend/src
├── api/           React Query hooks (one place for all server state)
├── lib/           axios client, types, zod schemas, helpers
├── context/       auth + theme
├── components/    ui kit, layout, charts, shared leave widgets
└── pages/         employee/, manager/, admin/, common/
```

### Data model

```mermaid
erDiagram
    EMPLOYEE ||--o{ EMPLOYEE : "manages"
    EMPLOYEE ||--o{ LEAVE_BALANCE : has
    EMPLOYEE ||--o{ LEAVE_REQUEST : applies
    EMPLOYEE ||--o{ BALANCE_TRANSACTION : "ledger"
    LEAVE_REQUEST ||--o{ BALANCE_TRANSACTION : "debit / refund"
    EMPLOYEE ||--o{ NOTIFICATION : receives
    HOLIDAY
    JOB_RUN
```

Every change to a balance writes a row to `balance_transaction`: opening balance, debit, refund, grant or monthly accrual. Each row records who made the change and why. This means you can always explain how a balance got to its current value.

---

## Interview concepts covered, and where to find them

| Topic | What to talk about | Where |
|---|---|---|
| **Authentication** | Stateful session with an `HttpOnly`, `SameSite=Lax` cookie. Login goes through the `AuthenticationManager` and saves the security context to the session. The session ID is rotated on login to defend against session fixation. | [`AuthService`](backend/src/main/java/com/lms/auth/AuthService.java), [`SecurityConfig`](backend/src/main/java/com/lms/config/SecurityConfig.java) |
| Session vs JWT | Sessions can be revoked instantly and the cookie can't be read by JavaScript. JWTs are stateless but hard to revoke. A SPA served from the same origin doesn't need JWTs. | `SecurityConfig` |
| **CSRF** | Cookie-to-header (double-submit) token: `XSRF-TOKEN` cookie plus `X-XSRF-TOKEN` header. Axios retries once when the token is stale. | [`SpaCsrfTokenRequestHandler`](backend/src/main/java/com/lms/security/SpaCsrfTokenRequestHandler.java), [`api.ts`](frontend/src/lib/api.ts) |
| Password security | BCrypt hashing, a password strength rule, lockout after 5 failed attempts for 15 minutes, the same error message for a wrong username or a wrong password (so attackers can't find valid usernames), the hash erased from memory after login, and a temporary password that must be changed (enforced by a server-side filter). | [`PasswordChangeRequiredFilter`](backend/src/main/java/com/lms/security/PasswordChangeRequiredFilter.java), [`CredentialGenerator`](backend/src/main/java/com/lms/employee/CredentialGenerator.java) |
| **Authorization** | Role hierarchy `ADMIN > MANAGER > EMPLOYEE`, `@PreAuthorize` on methods, URL rules, and a separate data-level check: "only the direct manager can act on this request". | [`AccessPolicy`](backend/src/main/java/com/lms/security/AccessPolicy.java) |
| **State machine** | The allowed transitions are declared in the enum, and an illegal transition throws an exception. | [`LeaveStatus`](backend/src/main/java/com/lms/leave/LeaveStatus.java) |
| **Transactions & concurrency** | `@Transactional` service methods. `@Version` optimistic locking stops two managers from approving the same request at once, and stops two requests from spending the same balance. | [`LeaveBalance`](backend/src/main/java/com/lms/balance/LeaveBalance.java), [`LeaveService`](backend/src/main/java/com/lms/leave/LeaveService.java) |
| Ledger / audit trail | Balance changes are append-only transactions. JPA auditing fills `createdBy` and `createdAt`. | [`BalanceService`](backend/src/main/java/com/lms/balance/BalanceService.java) |
| **Scheduling & idempotency** | `@Scheduled` cron job plus a catch-up at startup. A unique `(job_name, period)` row guarantees each month is credited exactly once, even after restarts or when several instances run. | [`MonthlyAccrualService`](backend/src/main/java/com/lms/scheduler/MonthlyAccrualService.java) |
| Event-driven design | Notifications are sent from `@TransactionalEventListener(AFTER_COMMIT)`, so a failed approval never sends a notification. | [`NotificationListener`](backend/src/main/java/com/lms/notification/NotificationListener.java) |
| **JPA performance** | `@EntityGraph` fetch plans and a `GROUP BY` count query instead of a query per row (avoids N+1), JDBC batching, `open-in-view: false`, and paging. | [`EmployeeRepository`](backend/src/main/java/com/lms/employee/EmployeeRepository.java) |
| Schema management | Flyway migrations own the schema; Hibernate only validates it. Constraints are also enforced in the database (`CHECK balance >= 0`, unique keys). | [`db/migration`](backend/src/main/resources/db/migration) |
| Hierarchical data | Self-referencing `manager_id`, org chart built in memory with one query, and cycle detection when a manager is reassigned. | [`EmployeeService`](backend/src/main/java/com/lms/employee/EmployeeService.java) |
| **API design & errors** | REST resources, DTO records with Bean Validation, and RFC 7807 `ProblemDetail` errors with machine-readable codes (`INSUFFICIENT_BALANCE`, ...). | [`GlobalExceptionHandler`](backend/src/main/java/com/lms/common/exception/GlobalExceptionHandler.java) |
| Observability | A correlation ID on every request is logged through MDC and returned in a response header. Actuator health endpoint. OpenAPI/Swagger docs. | [`CorrelationIdFilter`](backend/src/main/java/com/lms/config/CorrelationIdFilter.java) |
| Testability | An injected `Clock`, so date logic is deterministic in tests. Unit tests use Mockito; integration tests use MockMvc with real sessions and CSRF. | [`backend/src/test`](backend/src/test/java/com/lms) |
| **React architecture** | Server state in TanStack Query (cache, invalidation after changes) and client state in context. Code split per route with `lazy`/`Suspense`. Error boundary. | [`hooks.ts`](frontend/src/api/hooks.ts), [`App.tsx`](frontend/src/App.tsx) |
| Forms | `react-hook-form` with `zod` schemas, mirroring the backend validation. Server field errors are shown on the matching inputs. | [`schemas.ts`](frontend/src/lib/schemas.ts) |
| Route protection | `RequireAuth`, `RequireManager` and `RequireAdmin` guards. The server is still the authority on every check. | [`guards.tsx`](frontend/src/components/layout/guards.tsx) |
| Accessibility & UX | Labelled form fields, keyboard-friendly dialogs, a table view for every chart, dark mode, and a responsive layout. | [`components/`](frontend/src/components) |
| **DevOps** | Multi-stage Docker builds, a non-root container, health checks, nginx as a reverse proxy, and a CI pipeline that runs tests and builds the images. | [`docker-compose.yml`](docker-compose.yml), [`ci.yml`](.github/workflows/ci.yml) |

### Design decisions worth explaining

- **Why deduct days when the employee applies instead of when the manager approves?** Otherwise an employee with 2 days left could submit three 2-day requests and all of them would look valid. Reserving the days at apply time keeps the shown balance honest and makes approval a simple status change.
- **Why a ledger instead of updating a single balance number?** It makes every change auditable, explains disputes ("why do I have 7 days?"), and lets the monthly job be checked after it runs.
- **Why sessions instead of JWT?** The SPA and the API share an origin, so a cookie session is simpler and can be revoked straight away. Keeping the cookie `HttpOnly` is the stronger defence against XSS. CSRF protection covers the one weakness cookies add.
- **Why an `AccessPolicy` on top of roles?** Roles answer "can a manager approve leave?" The policy answers "can *this* manager approve *this* request?" That second check is where real authorization bugs (IDOR) happen.

---

## Tests

```bash
cd backend  && ./mvnw test      # 81 tests: unit + MockMvc integration
cd frontend && npm test         # 16 tests: schemas, utils, components
```

The integration tests cover the full workflow over HTTP with real sessions and CSRF tokens:
- login and lockout
- the forced password change
- applying, approving, rejecting and cancelling leave, and the balance after each step
- a non-direct manager getting `403`
- accrual idempotency
- detecting cycles in the org chart

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `LMS_DB_URL` | `jdbc:h2:file:./data/lms;AUTO_SERVER=TRUE` | JDBC URL |
| `LMS_SEED` | `true` | Load the demo organisation on an empty database |
| `LMS_H2_CONSOLE` | `true` | Enable `/h2-console` (switched off in Docker) |
| `LMS_SECURE_COOKIE` | `false` | Set the `Secure` flag on the session cookie (turn on behind HTTPS) |

The accrual schedule and time zone are set in [`application.yml`](backend/src/main/resources/application.yml) (`app.accrual`).

## Possible next steps

- PostgreSQL profile, with Testcontainers for the integration tests
- Email notifications (the event listener is already the extension point)
- Spring Session with Redis for horizontal scaling
- Leave policies per country or per grade, and carry-forward caps at year end
- End-to-end tests with Playwright in CI
