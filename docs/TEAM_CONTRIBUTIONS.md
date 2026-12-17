# CampusResolve team responsibilities

These are module assignments for implementation, review and the viva. Each member should
demonstrate their own work and point to the relevant code in their GitHub pull request.

| Member | Ownership | Evidence to present |
| --- | --- | --- |
| 1 | Spring Boot health, registration, authentication and route permissions | Compare anonymous, student and admin responses to protected requests. |
| 2 | Complaint backend, request and response DTOs, controller, service, validation and ownership | Run the milestone 3 folder. Explain why the owner receives 200 and the second student receives 403. |
| 3 | MySQL setup, entities, keys, JPA repositories, transactions and query efficiency | Join both saved tickets to their owner and category, then explain the ID tie-break and entity graph. |
| 4 | Admin workflow and reporting in milestone 4 | Demonstrate contact privacy, assignment, transitions, retry behavior and SQL reconciliation. |
| 5 | React integration and demo in milestone 5 | Connect role-specific screens to the documented API and handle validation errors. |

Members 2 and 3 share the creation transaction. Member 2 explains when the service
builds the display code. Member 3 explains when MySQL assigns the ID and when Hibernate
writes the code. Compare the same ticket in [Postman and SQL](API_TESTING.md#milestone-3-student-complaints)
using the [viva walkthroughs](TEAM_VIVA.md).

Member 4 is the intended presenter and reviewer for the [admin workflow](TEAM_VIVA.md#member-4-admin-workflow-and-reporting).
The starter supplied the routes and lifecycle rules. The milestone extends contact handling,
list queries, version checks and reporting. Member 4 should trace a rejected transition
with Member 1 and reconcile the dashboard with Member 3. These assignments describe
responsibility for the demo. Use actual commits and reviews to establish individual authorship.
