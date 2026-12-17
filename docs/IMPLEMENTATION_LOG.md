# CampusResolve implementation log

## Milestone 2 · Authentication and role-based security

### Starter inspection and implementation

The starter already had public registration, case-insensitive email lookup, a unique email
constraint, BCrypt, stateless HTTP Basic, an environment-seeded admin, public profile DTOs,
and backend enforcement of admin routes and complaint ownership. The remaining work was to
handle duplicates rejected at insert time, make the student-only submission rule explicit
in Spring Security, apply BCrypt's byte limit consistently, and verify the flows end to end.

- `SecurityConfig` now requires `STUDENT` at the complaint creation route. The admin rules
  and the service's resource ownership check cover admin operations and student tracking.
- `CampusPasswordEncoder` retains Spring Security BCrypt and rejects inputs over 72 UTF-8
  bytes when verifying. `StudentService` and `SeedData` enforce the same limit before hashing.
- `StudentService` keeps the case-insensitive precheck and flushes the insert inside the
  registration transaction. A uniqueness violation produces HTTP 409. `StudentController`
  returns a safe problem response for such service errors. Registration still assigns the
  student role server-side and returns the four public profile fields.
- `SeedData` still provisions a missing admin using local environment values and leaves an
  existing matching account alone. The seeded email is normalized with `Locale.ROOT`.
- `AuthenticationTest` starts the real backend on a random HTTP port with test-only H2.
  The Postman milestone folder uses generated student credentials and locally supplied
  admin credentials.

### Verified results

| Check | Result |
| --- | --- |
| `mvn -B -ntp test` on Java 21.0.11 | Passed. 18 tests, 0 failures, 0 errors, 0 skipped. |
| `mvn -B -ntp package` on Java 21.0.11 | Passed. Reran all 18 tests and produced an executable Spring Boot JAR. |
| Milestone 1 health regressions | All 3 existing health tests passed in both Maven runs. |
| Postman folder via Newman 6.2.2 against the packaged app and MySQL 9.6.0 | Passed. 15 requests and 25 assertions, 0 failures. |
| Two simultaneous registration requests for one email on MySQL | One HTTP 201 and one HTTP 409. Hibernate logged MySQL duplicate-key error 1062. |
| MySQL account storage after the live run | One seeded admin and two students, all with 60-character BCrypt-format hashes. No hash values were printed. |

The 15 authentication test cases cover successful registration, forged role input, duplicate
email under two cases, the database uniqueness error path, bad email and blank fields,
BCrypt storage and the UTF-8 length boundary, student and admin profile responses,
wrong or absent credentials, public health, the local Vite CORS preflight, role checks,
and owner-only student tracking. One test forces a missed duplicate precheck and observes
the real H2 constraint reject the insert. Profile assertions check that the response
contains exactly ID, name, email and role.

### Scope and remaining work

Stateless HTTP Basic is verified for the local demo. HTTPS and browser CSRF behavior in a
hosted deployment are outside this verification. React login and the full complaint
workflow acceptance matrix remain for their later milestones. The security suite creates
and updates a sample complaint only to exercise authorization. The implementation stops at
milestone 2.

See the [runbook](API_TESTING.md#milestone-2-authentication-and-roles) and the
[Member 1 walkthrough and viva](TEAM_VIVA.md#milestone-2--member-1-walkthrough).

## Milestone 3 · Student complaint management

The starter supplied the complaint entity, DTOs, category endpoint, transaction, ID-based
ticket generation and ownership check. The implementation retains stateless Basic Auth
and the existing admin-only list. The service now formats ticket codes with a stable
locale and flushes the ticket update before capturing the response. Both list queries
fetch related rows through an entity graph and break timestamp ties by descending ID.
The personal list accepts optional page and size parameters and preserves the array contract.

| Verification on Java 21 | Actual result |
| --- | --- |
| Maven test | 27 passed, 0 failures, 0 errors, 0 skipped |
| Maven package | Executable JAR built, all 27 passed again, 0 failures, 0 errors, 0 skipped |
| Test breakdown | 9 new complaint cases using H2, 15 authentication cases, 3 health cases |
| Newman against packaged app and isolated MySQL 9.6.0 | 19 requests, 32 assertions, zero failures |
| Direct SQL after the run | 2 rows and 2 distinct codes, CMP-2026-000001 and CMP-2026-000002 |
| Hibernate SQL inspection | List queries joined users, categories and optional staff. Personal queries included the owner predicate. The paged query included a LIMIT. |

Both rows joined to Demo Owner and Wi-Fi. Lab 204 and Library had the expected description,
PENDING status, populated creation and update times, NULL staff and NULL resolution time.
The second student had an empty list and received 403 on the owner's ticket. Admin reads
succeeded. The local verification database was disposable.

Repeated submissions were tested sequentially. Parallel submission load and forced
rollback between the two writes were not exercised. The unpaged lists can grow large.
The admin assignment, transitions and statistics acceptance work belongs to milestone 4.

## Milestone 4 · Admin complaint management and reporting

The starter provided Basic authentication, role checks, staff creation and lookup,
the optional staff relationship, sequential status changes and response DTOs.
This milestone adds a validated optional work email visible only to admins, positive
ID checks, conflict responses for overlapping writes, and microsecond timestamp precision.
The admin list accepts status, category ID and paging parameters and retains the existing
array shape. A single grouped query replaces four dashboard count queries. Assignment
is required to start work. Current-status retries return 200 without rewriting the row.

### Verification on 17 December 2026

| Executed check | Result |
| --- | --- |
| Maven test on Java 21 | 36 passed, zero failures, errors or skips |
| Maven package | 36 passed again, zero failures, errors or skips. Executable JAR built. |
| Maven breakdown | 9 admin workflow, 15 authentication, 9 student complaint, 3 health |
| Newman milestone 2 on MySQL | 15 requests, 25 assertions, zero failures |
| Newman milestone 3 on MySQL | 19 requests, 32 assertions, zero failures |
| Newman milestone 4 on MySQL | 25 requests, 40 assertions, zero failures |

The packaged application used an isolated MySQL 9.6.0 database. Before submission
the dashboard returned all zeros and 0.0 percent. The three folders ran in order.
SQL then showed two pending tickets and CMP-2026-000003 resolved at
2026-12-17 06:31:08.418067 (database value), assigned to Demo Electrician in Electrical,
with version 4. The dashboard and SQL both showed 3 total, 2 pending, 0 in progress,
1 resolved and 33.33 percent. The retry preserved both timestamps. Hibernate logs
confirmed version predicates on updates, joined and filtered queue SQL with a limit,
and a grouped status count. The temporary verification instance was shut down.

The H2 suite rejects a stale detached entity. Simultaneous HTTP writes against MySQL
and upgrading a populated milestone 3 schema were not tested. The version check covers
overlapping database transactions. A later request based on an old browser screen loads
the latest row because this API has no client version precondition. Queue requests without
paging still return every match. React integration is scheduled for milestone 5.

See the [Postman and SQL walkthrough](API_TESTING.md#milestone-4-admin-workflow)
and [Member 4 viva](TEAM_VIVA.md#member-4-admin-workflow-and-reporting).
