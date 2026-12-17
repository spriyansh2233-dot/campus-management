# CampusResolve — LNCT × HCL Mini Hackathon PS1

Educational backend starter for **Smart Campus Complaint & Issue Management System**.

**Milestone 1** covers Java 21 startup, the MySQL connection, JPA mappings and
the public health endpoint. Start with the [architecture and five-member plan](docs/ARCHITECTURE.md),
then follow the [milestone 1 tests](docs/API_TESTING.md#milestone-1-smoke-test)
and use the [team viva guide](docs/TEAM_VIVA.md) to prepare the walkthrough.

**Milestone 2** covers registration, stateless HTTP Basic and backend role checks.
Run the [authentication and roles folder](docs/API_TESTING.md#milestone-2-authentication-and-roles)
in Postman after configuring your local demo admin.

**Milestone 3** covers student submission and tracking. Run the [two-student Postman demo](docs/API_TESTING.md#milestone-3-student-complaints)
and compare the results with MySQL. See [team responsibilities](docs/TEAM_CONTRIBUTIONS.md)
and the [verification log](docs/IMPLEMENTATION_LOG.md).

**Milestone 4** covers staff assignment, status changes and admin reporting.
Run the [admin demo and SQL checks](docs/API_TESTING.md#milestone-4-admin-workflow)
with a locally seeded admin. See the [Member 4 walkthrough](docs/TEAM_VIVA.md#member-4-admin-workflow-and-reporting).

## Current scope

Backend includes student registration, role-based HTTP Basic authentication, complaint creation,
student tracking, admin complaint listing, staff assignment, status transitions, seeded categories,
and database-derived dashboard statistics. The React + Vite frontend provides dedicated Student
and Admin portals (`/login`, `/admin/login`, `/register`, `/student/*`, `/admin/*`).

The project is provided as a starting point. Every team member should understand, adapt, test,
and contribute to the implementation rather than submit code they cannot explain.

## Stack
- Java 21, Spring Boot 4.2.0, Maven
- Spring Web MVC, Spring Security, Spring Data JPA, Jakarta Validation
- MySQL, Postman
- React + Vite, Tailwind CSS, React Router, Axios for the frontend; GitHub for team collaboration

## Prerequisites
1. Install JDK 21 (`java -version`).
2. Install Node.js 20+ (`node -v`) and npm.
3. Install and start MySQL; ensure you know your MySQL username and password.
4. Run `database/create_database.sql` (or `database/schema.sql` for the full schema) in MySQL Workbench or `mysql` CLI.

## Environment variables (Windows PowerShell)
```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "YOUR_LOCAL_MYSQL_PASSWORD"
$env:ADMIN_EMAIL = "admin@campus.test"
$env:ADMIN_PASSWORD = "ReplaceWithStrongLocalPass123"
```
Values are examples. Never commit secrets. The admin is seeded only if both ADMIN_* values
are provided at startup. Changing ADMIN_PASSWORD after admin creation does **not** update
its password in the DB.

## Start backend
```powershell
cd backend
mvn spring-boot:run
```
Open `http://localhost:8080/api/health` for the database-backed health check.
Set `DB_URL` if using a different MySQL host, port or schema.

## Start frontend
```powershell
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173/login` for Student login (`/register` to create a student account) or `http://localhost:5173/admin/login` for Admin login.

## Test complete workflow

Use the numbered requests outside the milestone folders for the full workflow.
Import `postman/CampusResolve.postman_collection.json` into Postman and set your local
student and admin credentials, or follow `docs/API_TESTING.md`. Workflow:
1. Register student (201).
2. Authenticate via Basic Auth and check `/api/auth/me`.
3. List categories and submit complaint (201, PENDING).
4. Admin creates a staff record, assigns it, progresses to IN_PROGRESS and RESOLVED.
5. Student checks own complaint status, admin checks statistics.

## Core endpoints
| Method | Endpoint | Access |
|---|---|---|
| GET | `/api/health` | Public |
| POST | `/api/students/register` | Public |
| GET | `/api/auth/me` | Authenticated |
| GET | `/api/categories` | Authenticated |
| POST | `/api/complaints` | Student |
| GET | `/api/complaints/my` | Authenticated |
| GET | `/api/complaints/{id}` | Owner or admin |
| GET | `/api/complaints` | Admin |
| POST | `/api/staff` | Admin |
| GET | `/api/staff` | Authenticated |
| PUT | `/api/complaints/{id}/assign` | Admin |
| PUT | `/api/complaints/{id}/status` | Admin |
| GET | `/api/complaints/dashboard` | Admin |

## Architecture
```
React UI (Student & Admin Portals) -> Spring Security -> Controller -> Service -> Repository -> MySQL
```
Entities: `AppUser` (STUDENT or ADMIN), `Category`, `Staff`, `Complaint`.
Ticket codes are derived from unique MySQL IDs; statuses follow PENDING -> IN_PROGRESS -> RESOLVED.

## Remaining submission checklist
- Push committed code to your GitHub repository.
- Run and verify the included Postman collection against your local database; export execution evidence.
- Prepare demo recording/screenshots and presentation.
- Discuss production security limitations openly.

**Security:** HTTP Basic sends credentials on each request. Use it only over local development or
HTTPS and avoid saving passwords in browser storage. Use a more robust authentication scheme
before public deployment. No production hardening is implied.

## Viva preparation
See `docs/VIVA_QA.md` (37 questions grouped by team member).
