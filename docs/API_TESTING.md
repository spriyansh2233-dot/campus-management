# Postman walkthrough: CampusResolve backend

## Milestone 1 smoke test

1. Verify JDK 21 and Maven with `java -version` and `mvn -version`.
2. Start MySQL and run [create_database.sql](../database/create_database.sql) in MySQL Workbench or with the MySQL client. Use a local MySQL account with access to the `campusresolve` schema, including permission to create and update its tables.
3. In PowerShell, from the folder containing `README.md`, run the tests and start the application.

   ```powershell
   cd backend
   mvn test
   $env:DB_USERNAME = 'your_mysql_user'
   $env:DB_PASSWORD = 'your_local_password'
   mvn spring-boot:run
   ```

   For a custom database address, set `DB_URL` before startup, for example
   `jdbc:mysql://127.0.0.1:3307/campusresolve?connectionTimeZone=UTC`.
   The health unit tests use a mocked datasource. The authentication integration tests use
   in-memory H2. Both run with MySQL stopped.

4. Import the [Postman collection](../postman/CampusResolve.postman_collection.json)
   and send **01 Health** without credentials, or run
   `curl.exe -i http://localhost:8080/api/health` in a second PowerShell window.
   Expect HTTP 200 and `{"status":"UP","application":"CampusResolve"}`.
5. In MySQL, verify the tables, complaint foreign keys and category seed.

   ```sql
   USE campusresolve;
   SHOW TABLES;
   SHOW CREATE TABLE complaints;
   SELECT name FROM categories ORDER BY name;
   ```

   On a fresh database, expect `users`, `categories`, `staff` and `complaints`,
   foreign keys from `complaints` to the other three tables, and six categories.
6. On a disposable local MySQL instance, stop MySQL after the backend has started and
   repeat the health request. Expect HTTP 503 with status `DOWN`. Restart MySQL and
   repeat to check for HTTP 200. Starting the application with MySQL already offline
   can fail during schema initialization.

## Milestone 2 authentication and roles

1. Complete the MySQL setup and public health check above. Before starting the backend, set
   `ADMIN_EMAIL` to a dedicated local demo address and `ADMIN_PASSWORD` to a local
   password with at least 12 characters and at most 72 UTF-8 bytes. A startup with those
   variables creates a missing admin. An address already in use is left alone, and a
   previously seeded password is retained.
2. Import [the collection](../postman/CampusResolve.postman_collection.json).
   Set collection or Postman environment variables `baseUrl`, `adminEmail` and
   `adminPassword`. Use local values for credentials and keep them out of exports.
3. Run **Milestone 2 - Authentication and roles** in the Collection Runner. Run the
   folder in order. Its registration request generates a new throwaway student for each
   run, so the first registration expects strictly 201 and the duplicate expects strictly
   409. The first payload includes an attempted `ADMIN` role and must return `STUDENT`.
4. Inspect the test results for field validation (400), correct student and admin profiles (200),
   failed or missing authentication (401), student requests to admin routes (403), and admin
   access to the dashboard (200). Assignment and status denial requests can use any numeric
   complaint ID because the role check runs before the complaint lookup.

In Postman, protected requests use **Authorization → Basic Auth** with the email as the
username. Supply those credentials on **every protected request**. `GET /api/auth/me`
returns only `id`, `name`, `email`, and `role`. It does not issue a session cookie or a
token. The anonymous profile check immediately after a successful request demonstrates this.

To run the same folder in CI or a terminal, install Newman and use a local Postman
environment file containing the three values above. For example, save it as
`CampusResolve.local.postman_environment.json` in your temporary directory.

```powershell
newman run postman/CampusResolve.postman_collection.json --folder "Milestone 2 - Authentication and roles" -e "$env:TEMP\CampusResolve.local.postman_environment.json"
```

To verify BCrypt storage, run `mvn test` from `backend`. The integration test reads the
stored hash and verifies it with the application encoder. The API intentionally exposes no
credential fields, so the collection checks the response profile rather than inspecting the hash.

## Full complaint demo

Use the numbered requests outside the milestone folder for the full demo. Set
`studentEmail` and `studentPassword` in your local Postman environment and use the same
values for registration and later Basic Auth requests.

## 1. Check backend
`GET http://localhost:8080/api/health` (no auth)
Expected: HTTP 200, `{ "status": "UP", "application": "CampusResolve" }`.

## 2. Register student
`POST http://localhost:8080/api/students/register` (no auth)
Content-Type: application/json
```json
{"name":"Demo Student","email":"student@example.com","password":"StrongDemoPass123"}
```
Expected: 201, user role STUDENT, no password in response.

## 3. Verify login
`GET http://localhost:8080/api/auth/me`
Basic Auth = `student@example.com` / `StrongDemoPass123`
Expected: 200, student profile. Without auth expect 401.

## 4. Get categories
`GET http://localhost:8080/api/categories`
Basic Auth = student
Expected: array including Wi-Fi and Electrical; choose a returned category ID.

## 5. Create complaint
`POST http://localhost:8080/api/complaints`
Basic Auth = student
```json
{"categoryId":1,"location":"Block A, Lab 204","description":"Wi-Fi not connecting"}
```
Expected: 201, ticket code such as CMP-2026-000001, status PENDING.
Category ID is illustrative; use the actual ID returned from step 4.

## 6. Student's complaints
`GET http://localhost:8080/api/complaints/my` with student credentials.
Expected: complaints belonging to that student.

## 7. Create staff (admin)
Set ADMIN_EMAIL and ADMIN_PASSWORD before **first** backend startup to seed a demo admin.
`POST http://localhost:8080/api/staff` with admin Basic Auth:
```json
{"name":"Ramesh Kumar","department":"IT Maintenance"}
```
Expected: 201 with a staff ID.

## 8. Assign complaint (admin)
`PUT http://localhost:8080/api/complaints/1/assign` with admin Basic Auth:
```json
{"staffId":1}
```
Expected: 200, assignedStaff now has the staff member's name.
Use actual complaint and staff IDs from responses.

## 9. Progress complaint (admin)
`PUT http://localhost:8080/api/complaints/1/status`:
```json
{"status":"IN_PROGRESS"}
```
Repeat with `{"status":"RESOLVED"}`. Valid lifecycle: PENDING -> IN_PROGRESS -> RESOLVED.

## 10. Dashboard (admin)
`GET http://localhost:8080/api/complaints/dashboard` with admin Basic Auth.
Expected: status counts and resolutionRatePercent.

## Negative tests
- Student attempts `GET /api/complaints` -> 403.
- Student attempts to view someone else's complaint -> 403.
- Unauthenticated student create -> 401.
- Invalid category -> 404.
- Resolve complaint without moving to IN_PROGRESS -> 409.
- Mark IN_PROGRESS without assigning staff -> 409.
- Duplicate student email -> 409 (the precheck or the database uniqueness constraint rejects it).

Use loopback for local HTTP testing and HTTPS for any networked use. Browser-native Basic
Auth can reuse cached credentials, so a hosted browser deployment requires a CSRF review.
Keep demo credentials out of persistent browser storage.

## Milestone 3 student complaints

1. Follow the milestone 2 startup steps with MySQL and a seeded admin. Import the updated
   collection and set local values for `baseUrl`, `adminEmail` and `adminPassword`.
2. Run **Milestone 3 - Student complaints** in order in Postman's Collection Runner.
   The first request generates unique addresses for two student accounts and a disposable
   password. Both accounts use the milestone 2 registration API. Each protected request
   uses Basic Auth. Each run creates two students and two complaints in the selected database.
3. **Demo Owner** selects the seeded Wi-Fi category and submits two reports. Check for 201,
   distinct codes, pending status, timestamps and empty assignment and resolution fields.
   Use numeric `m3Id` in the detail URL. `m3Code` holds the readable code.
4. Compare the newest-first list with `GET /api/complaints/my?page=1&size=1`.
   Page 1 returns the older of the two tickets. With either parameter present, the defaults
   are page 0 and size 20. Use a nonnegative page and size 1–100. Omitting both returns
   the full personal array.
5. **Demo Other** sees an empty personal list and receives 403 on the owner's ticket.
   The owner also gets 403 for the admin list. The admin can read the list and details.
   Missing records produce 404, blank text produces 400, anonymous submission produces
   401 and admin submission produces 403.
6. In MySQL Workbench, use the generated `m3Owner` email from the registration request
   in the first statement. Compare the returned codes, locations and status with Postman.

```sql
USE campusresolve;
SET @owner_email = 'replace-with-the-generated-owner-email';
SELECT c.id, c.ticket_code, u.name AS student, k.name AS category,
       c.location, c.description, c.status, c.staff_id, c.resolved_at,
       c.created_at, c.updated_at
FROM complaints c
JOIN users u ON u.id = c.student_id
JOIN categories k ON k.id = c.category_id
WHERE u.email = @owner_email
ORDER BY c.created_at DESC, c.id DESC;

SELECT COUNT(*) AS tickets, COUNT(DISTINCT c.ticket_code) AS distinct_codes
FROM complaints c JOIN users u ON u.id = c.student_id
WHERE u.email = @owner_email;
SHOW CREATE TABLE complaints;
```

For a fresh run, expect two rows and two distinct codes. The library report should appear
first. Both staff IDs and resolution timestamps should be NULL. For a command-line run
with the same local environment file as milestone 2, use the project root.

```powershell
newman run postman/CampusResolve.postman_collection.json --folder "Milestone 3 - Student complaints" -e "$env:TEMP\CampusResolve.local.postman_environment.json"
```

## Milestone 4 admin workflow

Use the milestone 2 startup and Basic Auth instructions. Start MySQL and the backend
with a dedicated seeded admin. Import the updated collection and configure local
`baseUrl`, `adminEmail` and `adminPassword` values. Run **Milestone 4 — Admin workflow**
in order. Each run creates one student, one complaint and one maintenance record.
Use a quiet demo database because the assertions compare totals before and after the run.

1. The folder generates a student, selects the seeded Electrical category, and submits a
   flickering light in Lab 404. Copy the returned numeric ID (`m4Id`) for SQL.
2. The admin profile must return ADMIN. Save the dashboard baseline after submission.
3. Create a staff record using `POST /api/staff` with
   `{"name":"Demo Electrician","department":"Electrical","email":"electrical@campus.test"}`.
   Email is optional. Check the returned `m4Staff` ID in the directory and confirm a
   student receives only ID, name and department.
4. Show the student denials (403) and anonymous dashboard denial (401).
   An attempt to start unassigned work returns 409. Unknown positive IDs return 404.
   Nonpositive assignment IDs, missing fields and invalid status names return 400.
5. As admin send `PUT /api/complaints/{{m4Id}}/assign` with `{"staffId":{{m4Staff}}}`.
   Assignment leaves the report pending. Trying to resolve immediately returns 409.
6. Use `PUT /api/complaints/{{m4Id}}/status` with `{"status":"IN_PROGRESS"}`.
   Inspect `GET /api/complaints?status=IN_PROGRESS&categoryId={{m4Category}}&page=0&size=10`.
   Page numbering starts at zero. Size ranges from 1 to 100. Omitting both returns all matches.
7. Send `{"status":"RESOLVED"}` to the status route. Repeat it to confirm HTTP 200 and
   unchanged timestamps. Reopening and reassignment return 409. For a concurrent edit
   conflict, reload the detail and decide whether the change still applies.
8. Compare `GET /api/complaints/dashboard` with the baseline. Pending decreases by one,
   resolved increases by one and total stays constant. As the owner, read the ticket again.
9. Run the following in MySQL Workbench. Substitute the numeric complaint ID from step 1.

```sql
USE campusresolve;
SET @ticket_id = 1;
SELECT c.ticket_code, c.status, c.version, c.updated_at, c.resolved_at,
       s.id AS staff_id, s.name, s.department
FROM complaints c LEFT JOIN staff s ON s.id = c.staff_id
WHERE c.id = @ticket_id;

SELECT status, COUNT(*) AS amount FROM complaints GROUP BY status;
SELECT COUNT(*) AS total,
       COALESCE(ROUND(100.0 * SUM(status = 'RESOLVED') / NULLIF(COUNT(*), 0), 2), 0)
       AS resolutionRatePercent
FROM complaints;
```

The join should show Demo Electrician and a resolution timestamp. A missing status group
counts as zero. The dashboard includes every complaint, including records from earlier runs.

For Newman, use the local environment file described in milestone 2 from the project root.

```powershell
newman run postman/CampusResolve.postman_collection.json --folder "Milestone 4 — Admin workflow" -e "$env:TEMP\CampusResolve.local.postman_environment.json"
```
