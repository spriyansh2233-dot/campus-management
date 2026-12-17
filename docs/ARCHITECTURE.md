# CampusResolve architecture

CampusResolve is a single Spring Boot application backed by MySQL. The planned React UI serves students and administrators. Postman exercises the same JSON API without the browser. Each milestone verifies one part of the starter before the team moves to the next.

## Request flow

```mermaid
flowchart LR
    React["React UI"] -->|HTTP and JSON| Security["Spring Security"]
    Postman -->|HTTP and JSON| Security
    Security --> MVC["Spring MVC controllers and DTOs"]
    MVC --> Services["Transactional services"]
    Services --> Repos["Spring Data JPA repositories"]
    MVC -->|Category and staff lookups| Repos
    Repos --> Hibernate
    Hibernate -->|JDBC| MySQL
    MVC -->|Health probe via DataSource| MySQL
```

Java 21 and Maven build the backend. Spring Security authenticates each protected HTTP Basic request, looks up users by email, and verifies BCrypt password hashes. `GET /api/auth/me` confirms identity and role for the current request. There is no server-side login session. Public registration always creates a student. Spring Security enforces student-only submission and admin-only operations. The complaint service checks ownership for student detail requests and permits admin access for complaint management. Response DTOs keep persistence fields such as password hashes out of API responses. The planned React login form will call the identity endpoint and hold demo credentials in memory. The configured Vite origin is `http://localhost:5173`.

## MySQL relationships

```mermaid
erDiagram
    USERS ||--o{ COMPLAINTS : submits
    CATEGORIES ||--o{ COMPLAINTS : classifies
    STAFF o|--o{ COMPLAINTS : assigned_to
```

| Table | Main fields and constraints |
| --- | --- |
| `users` | Generated PK `id`, name, unique email, BCrypt `password_hash`, role `STUDENT` or `ADMIN` |
| `categories` | Generated PK `id`, unique name |
| `staff` | Generated PK `id`, name, department, optional work email. Staff are maintenance assignment records. |
| `complaints` | Generated PK `id`, unique `ticket_code`, required `student_id → users.id`, required `category_id → categories.id`, optional `staff_id → staff.id`, location, description, status, creation/update/resolution timestamps |

Every complaint has one owner and one category. It can start without an assignee. A student, category, or staff member can be associated with many complaints. The service enforces the student role for complaint creation. The complaint service uses the generated numeric primary key to form a readable ticket code such as `CMP-2026-000001`. Creation and ticket assignment run in one transaction. Administrators use numeric IDs in routes, while the UI can show the readable ticket code.

The lifecycle is Pending → In Progress → Resolved. The JSON values are `PENDING`, `IN_PROGRESS`, and `RESOLVED`. Moving to In Progress requires an assigned staff member. Resolution records a timestamp. The dashboard counts the three statuses and calculates resolved ÷ total × 100, with zero when there are no complaints.

## Milestone 3 student complaints

1. A student calls `GET /api/categories` with Basic credentials. The controller returns
   ID and name pairs sorted by name. The student sends the chosen `categoryId`, a
   nonblank `location` (up to 160 characters) and a nonblank `description` (up to 1,000)
   to `POST /api/complaints`.
2. Spring Security requires the student role. MVC validates the request DTO.
   `ComplaintController` supplies the authenticated email to `ComplaintService`.
   The service looks up the student and category, trims the text and creates a pending
   complaint. Each required many-to-one association stores one foreign key. The staff
   link and resolution time start empty.
3. In a single write transaction, `saveAndFlush` inserts the row to obtain its MySQL
   identity. The ticket column allows NULL during that insert. The service formats
   the creation year and ID with at least six digits, independent of the server locale.
   The unique index protects the result. Concurrent inserts obtain different IDs.
   A second flush writes the code and runs `@PreUpdate` before DTO mapping.
   Flushing sends SQL. Commit makes the transaction durable. A runtime failure rolls
   the transaction back. Gaps in generated IDs are possible.
4. A successful response is HTTP 201 with numeric `id`, display `ticketCode`,
   category name, location, description, status, student name, optional staff name and
   the three timestamps. The DTO avoids recursive entity traversal and credential fields.
5. For `/my`, the repository filters by the caller's database ID before ordering or
   paging. Both lists sort by creation time descending, then ID descending.
   An entity graph fetches the student, category and optional staff with the list
   query to avoid per-row reads. DTO mapping runs inside read-only transactions.
   Detail lookup uses the numeric ID and checks ownership or admin role before mapping.

## Milestone 4 admin workflow

Spring Security verifies Basic credentials on each request. Existing admin rules protect
staff registration, the full queue, assignment, status updates and dashboard. The staff
controller uses the authenticated role to include optional work email for admins only.
Complaint responses expose the assigned name and student name through the existing DTO.

The controller binds numeric IDs and validates request bodies. The service loads the
complaint and staff row inside a transaction. Many complaints can reference one staff
member through the nullable `staff_id` foreign key. Assignment leaves status alone.
Reassignment is permitted while pending or in progress. Work requires an assignee.
Only the next forward status is allowed. A repeat of the current status returns 200
without a write. Resolution sets `resolvedAt` once and closes the ticket to reassignment
and reopening. The update callback records `updatedAt` with microsecond precision.

Hibernate checks `@Version` on writes and advances the version for each successful
change. The schema default of zero initializes existing rows when the column is added.
Overlapping writes to the same loaded version can produce HTTP 409. Reload before retrying.
The API accepts no client version, so sequential requests are evaluated against current
database state. The development schema uses Hibernate update for the new version and email columns.

The admin queue uses the same paging limits and entity graph as personal tracking.
Optional status and category predicates run before paging. The dashboard reads all
complaints independently of queue filters. A grouped count returns at most three
status groups. The service fills missing groups with zeros, sums the counts, and
rounds the resolution percentage to two decimals. Each GET refreshes the snapshot.

## Milestone 5 React integration

Vite serves React at http://localhost:5173. The Axios base URL includes /api and
can be set through VITE_API_BASE_URL. Spring allows this development origin,
Authorization and Content-Type, including the required GET, POST, PUT and OPTIONS.
The local API disables CSRF checks. Explicit Basic headers and an in-memory login
are suitable for this loopback demo. Browser-cached Basic credentials can still
create CSRF risk. A hosted deployment needs HTTPS and a browser-specific CSRF design.

AuthContext verifies credentials at GET /auth/me and keeps the profile and a
credentialed Axios client in memory. Logout and page reload discard that state.
React Router checks the returned role before rendering a portal. The security
filter chain and service enforce the actual role and ownership rules. The shared
client translates HTTP and network errors into actionable messages.

Pages own forms and filters. A shared loading hook refreshes GET requests on route,
filter or refresh changes and ignores stale results. The student overview counts
the authorized /complaints/my array. The admin overview reads /complaints/dashboard
and the latest queue separately. Lists use numeric IDs for navigation, ticketCode
for display and optional page and size parameters for arrays. Admin writes use
staffId or status and refresh server data after confirmation. Shared components
render responsive tables, cards, status badges, loading states and dialogs.

## REST API contract

| Method and path | Access | Request and successful response |
| --- | --- | --- |
| `GET /api/health` | Public | 200 with application name and `UP` when the datasource responds |
| `POST /api/students/register` | Public | `name`, `email`, `password` → 201 student profile |
| `GET /api/auth/me` | Valid Basic Auth | Email/password on this request → 200 profile and role |
| `GET /api/categories` | Signed in | 200 categories with IDs and names |
| `POST /api/complaints` | Student | `categoryId`, `description`, `location` → 201 complaint with ID, ticket code and status |
| `GET /api/complaints/my` | Signed in | 200 caller's complaints as an array. Optional zero-based `page` and `size` (1–100). Omitting both returns all. |
| `GET /api/complaints/{id}` | Owner or admin | 200 complaint details, including status and assignment |
| `GET /api/complaints` | Admin | 200 newest-first array. Optional `status`, `categoryId`, `page`, `size` |
| `GET /api/staff` | Signed in | 200 staff directory. Only admins receive work email |
| `POST /api/staff` | Admin | `name`, `department`, optional `email` → 201 staff record |
| `PUT /api/complaints/{id}/assign` | Admin | `staffId` → 200 updated complaint |
| `PUT /api/complaints/{id}/status` | Admin | `status` → 200 updated complaint |
| `GET /api/complaints/dashboard` | Admin | 200 total, pending, in-progress and resolved counts plus `resolutionRatePercent` |

Expect 400 for invalid input, 401 for missing or invalid authentication on protected routes, 403 for a role or ownership denial, 404 for missing records, 409 for duplicate registration or an invalid workflow transition, and 503 when the running backend cannot reach MySQL on a health request. Registration normalizes email, checks for an existing account, and also maps database uniqueness conflicts to 409. See the [Postman walkthrough](API_TESTING.md) and [implementation log](IMPLEMENTATION_LOG.md) for the tested milestone scope.

## Folder structure

| Path | Purpose |
| --- | --- |
| `backend/pom.xml` | Java version, Spring Boot and dependencies |
| `backend/src/main/java/com/campusresolve/` | Main application and packages listed below |
| `config/` | Security, CORS, password encoder, seed data |
| `controller/`, `dto/`, `exception/` | HTTP routes, wire formats, request-error handling |
| `service/` | Business rules, authorization by ownership, transaction boundaries |
| `entity/`, `repository/` | MySQL mappings and Spring Data access |
| `backend/src/main/resources/` | Datasource and Hibernate configuration |
| `backend/src/test/` | Automated backend tests |
| `database/` | Local database bootstrap SQL |
| `frontend/` | React + Vite app for student and admin screens |
| `postman/`, `docs/` | API collection, test walkthrough, architecture and viva notes |

## Five-member ownership

| Member | Module to implement and own | Demo and viva responsibility |
| --- | --- | --- |
| 1 | **Identity and security.** Integrate and test registration, sign-in, role routing, BCrypt and browser CORS in milestone 2. Own the Spring Boot entry point and health route in milestone 1. | Show public health, registration, successful sign-in and an admin-only request rejected for a student. |
| 2 | **Complaint backend.** Own request validation, submission, ticket generation, tracking and ownership checks. | Submit a report and demonstrate isolation between two students. |
| 3 | **JPA and database.** Own mappings, repository queries, constraints, transactions, bootstrap SQL and schema verification. | Show joins, unique tickets and persisted records in MySQL. |
| 4 | **Admin workflow and reporting.** Integrate staff creation and assignment, valid status transitions and dashboard counts. Cover negative cases in Postman. | Move a ticket from Pending to Resolved and reconcile the dashboard figures. |
| 5 | **React application and demo integration.** Implement shared API calls, registration/login, student submission and tracking screens, and admin queue and statistics views. | Run the browser flow from student report through admin resolution and show client error feedback. |

On GitHub, keep one shared repository. Work on milestone-sized branches, open pull requests with test evidence and have another member review before merging to `main`. Commit source, docs and the sanitized Postman collection. Use local environment variables for credentials.

## Milestone sequence

1. **Foundation:** Java 21 build, MySQL connection, JPA entities, health route and smoke tests.
2. **Identity:** Verify registration, login, duplicate email, password hashing and student/admin access with Postman.
3. **Student complaints:** Verify submission, unique tickets and owner-only tracking.
4. **Administration:** Verify staff assignment, status transitions and resolution statistics.
5. **React and demo:** Connect both role flows to the backend and test the end-to-end scenario.
