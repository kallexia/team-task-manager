
# Team Task Manager

## Project Overview

Team Task Manager is an internal task management application
developed for the Northwind Studio technical assessment.

It allows team leaders to create, assign and monitor tasks,
while team members can manage the progress of their assigned
work and communicate through task comments.

The application consists of an Angular frontend, a Spring Boot
REST API, a PostgreSQL database and Keycloak for authentication
and authorization.


## Implemented Features

### Backend

- REST API for task management
- Task creation, editing, deletion and reassignment
- Task lifecycle and business rule enforcement
- Server-side filtering and sorting
- PostgreSQL persistence with Spring Data JPA
- Flyway database schema management
- Request validation and centralized exception handling
- OAuth 2.0 Resource Server integration
- JWT signature, issuer, expiration and audience validation
- Role-based authorization and task ownership enforcement
- Keycloak Admin API integration
- Eligible assignee lookup and assignment validation
- Batch user identity and display name resolution
- Automated unit and integration tests
- Server-side task search by title and description
- Task comments with authenticated author identification
- Task status change history
- Automatic recording of successful status transitions
- Ownership-based authorization for comments and status history
- OpenAPI and Swagger UI documentation

### Frontend 

- Keycloak authentication and logout
- Role-based user interface
- Task list and task details
- Task creation, editing and deletion
- Task assignment and reassignment
- Task status management
- Server-side filtering by status and assignee
- Deadline and overdue task indicators
- Reactive forms and client-side validation
- Confirmation dialogs
- Loading, empty and error states
- Centralized API error handling
- Automated component and business logic tests
- Server-side task search with loading and error feedback
- Task comments and team collaboration
- Task status history within the task details dialog
- Automatic history refresh following successful status changes
- Chronological display of status changes with author and timestamp

### Deployment

- Multi-stage Docker builds for backend and frontend
- Nginx-based Angular application hosting
- Docker Compose orchestration
- Service health checks and startup dependencies
- Automatic Keycloak realm import
- Automatic Flyway database migrations
- Persistent PostgreSQL storage
- Automatic demo data initialization
- Automatic initialization of a dedicated PostgreSQL test database


## Technology Stack

| Component | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4.2.0 |
| Frontend | Angular 21, TypeScript |
| Database | PostgreSQL 17 |
| Persistence | Spring Data JPA, Hibernate |
| Database Migrations | Flyway |
| Validation | Jakarta Bean Validation |
| Backend Testing | JUnit, Mockito, AssertJ, MockMvc |
| Identity Provider | Keycloak 26.4.7 |
| Authentication | OAuth 2.0 / OpenID Connect |
| Backend Security | Spring Security, OAuth 2.0 Resource Server |
| Backend Build Tool | Maven |
| Frontend Package Manager | npm |
| Containerization | Docker, Docker Compose |
| Version Control | Git, GitHub |
| Frontend Testing | Vitest, Angular TestBed |
| Web Server | Nginx |
| Frontend Authentication | keycloak-js |
| API Documentation | Springdoc OpenAPI, Swagger UI |


## Project Structure

```text
team-task-manager/
├── backend/
├── frontend/
├── keycloak/
│   └── team-task-manager-realm.json
├── postgres/
│   └── init/
│       ├── 01-create-keycloak-db.sql
│       └── 02-create-test-db.sql
├── docker-compose.yml
├── .gitignore
└── README.md
```

- `backend/`: Spring Boot REST API.
- `frontend/`: Angular web application.
- `keycloak/`: Keycloak realm configuration and test users.
- `postgres/init/`: PostgreSQL initialization scripts.
- `docker-compose.yml`: Container configuration.
- `.gitignore`: Version control exclusion rules.

## Quick Start with Docker Compose

The application is designed to run as a complete
containerized stack.

### Prerequisites

- Docker
- Docker Compose
- Git

Java, Maven and Node.js are not required on the host
when running the containerized application.

### Start the Application

Clone the repository and navigate to its root directory.

Build and start all services:

```bash
docker compose up --build -d
```

Check the service status:

```bash
docker compose ps
```

Once the services are ready, open the application:

http://localhost:4200

The Docker Compose configuration provides shared, local-only
demo client-secret defaults for the backend and Keycloak.

A fresh installation does not require manual Keycloak client
configuration or manual database creation.

Existing PostgreSQL volumes preserve previously imported
Keycloak configuration. Changing environment variables does
not automatically update an existing realm or client configuration.

### Available Services

| Service | Address |
|---|---|
| Angular Frontend | http://localhost:4200 |
| Spring Boot Backend | http://localhost:8080 |
| Keycloak Admin Console | http://localhost:8081/admin/ |
| PostgreSQL | localhost:5433 |
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| OpenAPI Specification | http://localhost:8080/v3/api-docs |

### Stop the Application

```bash
docker compose down
```

Database contents and Keycloak configuration are preserved
in the PostgreSQL Docker volume.

Removing volumes with `docker compose down -v` permanently
deletes stored application data and Keycloak database contents.

## Demo Users

The Keycloak realm includes three demo application users.

| Username | Password | Role |
|---|---|---|
| assigner1 | Assigner123! | Assigner |
| assignee1 | Assignee123! | Assignee |
| assignee2 | Assignee456! | Assignee |

These accounts are intended exclusively for local
demonstration and assessment purposes.

## Demo Data

The Docker Compose environment automatically loads
40 sample tasks representing a fictional digital studio workflow.

The data includes activities related to client requirements,
UI design, website development, marketing, quality assurance
and project delivery.

### Task Distribution

| Status | Number of Tasks |
|---|---:|
| TODO | 12 |
| IN_PROGRESS | 12 |
| BLOCKED | 6 |
| DONE | 10 |
| Total | 40 |

Each assignee initially receives 20 tasks.

The demo dataset includes different priorities and deadlines,
allowing the evaluator to explore filtering, task ownership,
status transitions and overdue task indicators.

Demo data is initialized through a dedicated Flyway migration:

`backend/src/main/resources/db/demo/V2__seed_demo_tasks.sql`

The migration is enabled in the Docker Compose environment
and excluded from the automated test database configuration.

Flyway tracks executed migrations, preventing duplicate
demo records during normal application restarts.

## Backend Architecture

The backend follows a package-by-feature structure
with internal architectural layers.

```text
com.northwind.teamtaskmanager/
├── exception/
├── security/
├── task/
│   ├── controller/
│   ├── dto/
│   ├── entity/
│   ├── enums/
│   ├── mapper/
│   ├── repository/
│   └── service/
└── user/
    ├── client/
    ├── config/
    ├── controller/
    ├── dto/
    └── service/
```

### Architectural Layers

| Layer | Responsibility |
|---|---|
| Controller | REST endpoints and request validation |
| Service | Business logic and transaction management |
| Repository | Database access and query execution |
| Entity | Domain model and database mapping |
| DTO | Request and response data contracts |
| Mapper | Conversion between entities and DTOs |
| Exception | Centralized exception handling |
| Security | JWT authentication, role mapping and access control |
| Client | External identity provider communication |
| Config | Identity provider configuration properties |

This structure promotes separation of concerns,
maintainability and feature-level cohesion.

PostgreSQL is used for persistent storage,
while Flyway manages version-controlled database
schema migrations.

## Authentication and Security

The application uses Keycloak as its Identity and Access
Management (IAM) provider, following the OAuth 2.0
and OpenID Connect standards.

### Keycloak Configuration

| Configuration | Value |
|---|---|
| Realm | `team-task-manager` |
| Frontend Client | `team-task-manager-frontend` |
| Frontend Client Type | Public |
| Backend Client | `team-task-manager-backend` (confidential) |
| Backend Client Flow | Client Credentials |
| Authentication Flow | Authorization Code with PKCE (S256) |
| API Audience | `team-task-manager-api` |
| Application Roles | `assigner`, `assignee` |
| Access Token Lifetime | 300 seconds |

The realm configuration is stored in
`keycloak/team-task-manager-realm.json` and is automatically
imported during Keycloak startup if the realm does not
already exist.

Exported signing and encryption key providers have been
removed so that fresh installations generate their own
cryptographic keys.

The realm configuration includes both the public frontend
client and the confidential backend client.

The backend service account is configured with the
required realm-management permissions.

The backend client secret is supplied through environment
configuration and resolved during realm import, rather
than being stored directly in the realm JSON.

The Docker Compose configuration provides shared
client-secret configuration for Keycloak and the backend.

Demo credentials and configuration defaults are intended
for local development and assessment only.

### Backend Security

The Spring Boot backend operates as a stateless
OAuth 2.0 Resource Server.

JWT validation includes:

- Digital signature verification using Keycloak's public keys
- Issuer validation
- Expiration validation
- Audience validation

The `KeycloakJwtAuthenticationConverter` maps application
realm roles to Spring Security authorities:

- `assigner` → `ROLE_ASSIGNER`
- `assignee` → `ROLE_ASSIGNEE`

The JWT subject (`sub`) is used as the authenticated
user's identifier.

The security configuration uses:

- Stateless session management
- Bearer token authentication
- Explicit CORS configuration
- Disabled HTTP Basic and form-based authentication
- Deny-by-default access policy

CSRF protection is disabled because the REST API uses
bearer tokens in the Authorization header rather than
cookie-based authentication.

### Authorization and Task Ownership

Authorization is enforced at two levels:

- `SecurityConfig` restricts HTTP methods and endpoints by application role.
- `TaskService` enforces business permissions and task ownership using the
  authenticated identity supplied by `AuthenticatedUserFactory`.

Assignees can retrieve and change the status of their own tasks only.
Ownership is enforced through repository queries scoped to the JWT subject.

Cross-user access returns `404 Not Found` to avoid revealing task existence.

Assignees cannot filter tasks by status or assignee, but
they can search within their own assigned tasks.

Assigners can access all tasks and combine filtering with text search.
If both roles are present, assigner permissions take precedence.

Task comments and status history follow the same ownership rules.
Both roles can add comments to accessible tasks, with the author
identified through the authenticated JWT.

Status history is generated automatically by the backend
and is read-only through the public API.

### Identity and Assignee Management

Keycloak is the source of truth for user identities. The backend uses a
confidential client and the OAuth 2.0 Client Credentials flow to access
its Admin REST API. The service account uses read-only realm-management
permissions (`view-users`, `query-users`, `view-realm`).

- Only enabled users with the `assignee` role are eligible for assignment.
- Assignee eligibility is checked before task creation or update.
- Service access tokens are cached until shortly before expiration.
- User retrieval is paginated; display names are resolved in batches rather
  than through a separate request per task.
- Display names use first and last names, falling back to username and,
  for unresolved task identities, the stored user ID.
- Identity provider failures are reported as `503 Service Unavailable`.

### Authentication and API Request Sequence

The following diagram illustrates the implemented browser
authentication flow and authenticated API communication
between Angular, Keycloak, Spring Boot and PostgreSQL.

```mermaid
sequenceDiagram
    actor User
    participant UI as Angular
    participant KC as Keycloak
    participant API as Spring Boot API
    participant DB as PostgreSQL
    User->>UI: Open application
    UI->>KC: Authorization Code flow with PKCE
    KC-->>UI: Authorization code after login
    UI->>KC: Exchange code with PKCE verifier
    KC-->>UI: Access token
    UI->>API: API request with Bearer token
    API->>API: Validate JWT and endpoint permissions
    alt Authentication or role check fails
        API-->>UI: 401 or 403
    else Authorized task request
        API->>DB: Ownership-scoped or assigner query
        alt Task not accessible or missing
            API-->>UI: 404 Not Found
        else Accessible tasks
            opt Identity enrichment required
                API->>KC: Client Credentials token if needed
                KC-->>API: Service access token
                API->>KC: Admin API user lookup
                KC-->>API: User identities
            end
            API-->>UI: Task response
        end
    end
```

### Authentication Verification

| Test ID | Scenario | HTTP Status | Result |
|---|---|---|---|
| AUTH-01 | Missing access token | 401 | Passed |
| AUTH-02 | Invalid access token | 401 | Passed |
| AUTH-03 | Valid assigner token | 200 | Passed |
| AUTH-04 | Assignee on assigner-only endpoint | 403 | Passed |
| AUTH-05 | Incorrect token audience | 401 | Passed |
| AUTH-06 | Expired access token | 401 | Passed |

All six manual authentication scenarios have been
successfully verified using the local development environment.

AUTH-04 was performed during the initial assigner-only security stage.
The current role matrix below supersedes that temporary configuration.
Subsequent manual authorization checks and automated security tests
cover the implemented role and ownership restrictions. 

The Angular authentication integration and end-to-end
verification have been successfully completed.

Live security regression tests using the containerized
application confirmed authentication, role enforcement,
task ownership and restricted endpoint access.


## REST API

| Method | Endpoint | Description | Assigner | Assignee |
|---|---|---|---|---|
| GET | `/api/tasks` | Retrieve tasks | All tasks | Own tasks only |
| GET | `/api/tasks/{id}` | Retrieve a specific task | Allowed | Own task only |
| POST | `/api/tasks` | Create a task | Allowed | Forbidden |
| PUT | `/api/tasks/{id}` | Update or reassign a task | Allowed | Forbidden |
| DELETE | `/api/tasks/{id}` | Delete a task | Allowed | Forbidden |
| PATCH | `/api/tasks/{id}/status` | Update task status | Allowed | Own task only |
| GET | `/api/users/assignees` | Retrieve eligible assignees | Allowed | Forbidden |
| GET | `/api/tasks/{id}/comments` | Retrieve task comments | Allowed | Own task only |
| POST | `/api/tasks/{id}/comments` | Add a task comment | Allowed | Own task only |
| GET | `/api/tasks/{id}/status-history` | Retrieve task status history | Allowed | Own task only |

All allowed operations remain subject to business rules and request validation.

### Filtering, Searching and Sorting
The task list endpoint supports the following optional
query parameters:

| Parameter | Description | Allowed Roles |
|---|---|---|
| `status` | Filter tasks by status | Assigner |
| `assigneeId` | Filter tasks by assignee | Assigner |
| `search` | Search tasks by title or description | Assigner, Assignee |

Assigners can combine status filtering, assignee filtering
and text search.

Assignees can search only within their own assigned tasks
and are forbidden from supplying status or assignee filters.


Example:

```http
GET /api/tasks?status=TODO&search=website
```

Filtering and searching are performed at the database level.
Tasks are sorted by creation date in descending order.

All task endpoints require a valid OAuth 2.0 bearer access token.

## Task Lifecycle & Business Rules


New tasks are initialized with the `TODO` status.

The supported status transitions are:

```mermaid
stateDiagram-v2
    [*] --> TODO
    TODO --> IN_PROGRESS
    IN_PROGRESS --> BLOCKED
    BLOCKED --> IN_PROGRESS
    IN_PROGRESS --> DONE
    DONE --> [*]
```

### Design Decisions and Assumptions

- DONE is considered a terminal status.
- Same-status requests are accepted as no-op transitions.
- A task is overdue when its deadline is earlier than
  the current date and its status is not DONE.
- Past deadlines are permitted.
- Task descriptions are optional.
- Task identifiers, creator identifiers and creation
  timestamps cannot be modified through the update endpoint.
- User identifiers are stored as strings to support
  integration with Keycloak.
- User identities are managed externally by Keycloak rather than duplicated
  in the application database; no local user foreign key is required.
- Creator identity is derived from the validated JWT, not from request data.
- Batch identity resolution reduces per-task network requests. The current
  implementation retrieves paginated realm users; a more targeted lookup
  or bounded identity cache may be appropriate for larger deployments.
- Identity enrichment introduces a runtime dependency on Keycloak. A provider
  outage can affect task reads as well as writes. Database transactions do
  not provide atomic consistency across Keycloak and PostgreSQL.


## Additional Features

### Server-side Task Search

Users can search tasks by title or description.

Search is performed by the backend at the database level
rather than by filtering previously retrieved frontend data.

Search respects application roles and task ownership rules.
Assignees can never retrieve tasks belonging to other users
through the search functionality.

### Task Comments

Both assigners and assignees can add comments to tasks
they are authorized to access.

Each comment includes:

- Comment content
- Author identity
- Author display name
- Creation timestamp

The comment author is determined from the authenticated
JWT rather than supplied by the frontend.

Comments are persisted in PostgreSQL and displayed
within the task details dialog in chronological order.

Deleting a task also removes its associated comments.

### Task Status Change History

The application automatically records successful task
status transitions.

Each history entry contains:

- Task identifier
- Previous status
- New status
- Identity of the authenticated user
- Change timestamp

The task status update and its history entry are persisted
within the same database transaction.

Invalid transitions and same-status requests do not
generate history entries.

Status history is displayed within the task details
dialog in reverse chronological order.

The frontend automatically refreshes the history after
a successful status update.

History entries are read-only through the public API
and are deleted when their associated task is deleted.

This feature provides operational traceability rather
than a permanent or tamper-resistant audit log.

### OpenAPI and Swagger UI

The REST API is documented using Springdoc OpenAPI.

Swagger UI provides an interactive interface for exploring
API endpoints, request parameters, response structures and
authentication requirements.

Protected API operations still require a valid access token.

## Validation & Error Handling

Request validation is implemented using Jakarta
Bean Validation.

Centralized exception handling is implemented using
@RestControllerAdvice and Spring's ProblemDetail,
following RFC 9457.

| HTTP Status | Description |
|---|---|
| 200 OK | Successful retrieval or update |
| 201 Created | Successful task creation |
| 204 No Content | Successful task deletion |
| 400 Bad Request | Invalid request data, parameters or ineligible assignee |
| 401 Unauthorized | Missing or invalid access token |
| 403 Forbidden | Insufficient permissions to access the resource |
| 404 Not Found | Task does not exist or is not accessible to the assignee |
| 409 Conflict | Invalid task status transition |
| 503 Service Unavailable | Identity provider unavailable |

Authentication and access-denied failures are handled by Spring Security.
Business exceptions, including inaccessible tasks, invalid assignees and
identity provider failures, are mapped by the centralized exception handler.


## Prerequisites

For local development:

- JDK 21 or compatible newer version
- Node.js 24
- npm
- Docker and Docker Compose
- Git

The Maven Wrapper is included in the backend project.

## Local Development Setup

### 1. Start PostgreSQL and Keycloak

From the root directory:

```bash
docker compose up -d postgres keycloak
```

Verify the container status:

```bash
docker compose ps
```

Keycloak automatically imports the Team Task Manager realm
during startup if the realm does not already exist.

Keycloak Admin Console: http://localhost:8081/admin/

OpenID Connect Discovery Endpoint:

http://localhost:8081/realms/team-task-manager/.well-known/openid-configuration

PostgreSQL hosts three separate databases:

| Database | Purpose |
|---|---|
| `team_task_manager` | Application data |
| `keycloak` | Identity provider data |
| `team_task_manager_test` | Automated integration tests |

The Keycloak and test databases are automatically initialized
through the SQL scripts located in `postgres/init/` when
a new PostgreSQL data volume is created.

Wait until Keycloak has completed its startup and verify
that the OpenID Connect Discovery Endpoint is accessible
before testing authenticated API requests.

### 2. Start the Backend

The confidential backend client and its service account
configuration are included in the Keycloak realm import.

For standalone backend development, provide the backend
process with the client secret matching the imported
Keycloak configuration.

Do not expose production secrets in the repository
or frontend application.

| Environment variable | Local default / purpose |
|---|---|
| `KEYCLOAK_SERVER_URL` | `http://localhost:8081` |
| `KEYCLOAK_REALM` | `team-task-manager` |
| `KEYCLOAK_CLIENT_ID` | `team-task-manager-backend` |
| `KEYCLOAK_CLIENT_SECRET` | Must match the Keycloak backend client secret; Docker Compose provides a local demo default |
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8081/realms/team-task-manager` |
| `KEYCLOAK_JWK_SET_URI` | `http://localhost:8081/realms/team-task-manager/protocol/openid-connect/certs` |
| `KEYCLOAK_AUDIENCE` | `team-task-manager-api` |
| `CORS_ALLOWED_ORIGIN` | `http://localhost:4200` |


For local development using the default Docker Compose configuration:

```powershell
$env:KEYCLOAK_CLIENT_SECRET = "ttm-local-demo-client-secret"
```

If a custom client secret was configured, use the matching value instead.

Start the backend from the same terminal:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Backend URL: http://localhost:8080

### 3. Start the Frontend

Open a separate terminal from the root directory:

```powershell
cd frontend
npm.cmd ci
npm.cmd start
```

Frontend URL: http://localhost:4200

### Local Service Ports

| Service | Host Port |
|---|---|
| Angular | 4200 |
| Spring Boot | 8080 |
| Keycloak | 8081 |
| PostgreSQL | 5433 |


## Backend Testing


The backend includes automated unit tests,
repository integration tests and MVC slice tests.

### Test Suite Overview

| Test Class | Test Type | Test Cases |
|---|---|---:|
| TaskRepositoryTest | Integration | 9 |
| TaskStatusTest | Unit | 17 |
| TaskMapperTest | Unit | 8 |
| TaskServiceTest | Unit | 32 |
| TaskControllerTest | MVC Slice | 16 |
| KeycloakJwtAuthenticationConverterTest | Unit | 6 |
| SecurityAuthorizationTest | MVC Security Slice | 22 |
| UserServiceTest | Unit | 12 |
| TaskCommentRepositoryTest | Integration | 5 |
| TaskCommentServiceTest | Unit | 9 |
| TaskCommentControllerTest | MVC Slice | 9 |
| TaskStatusHistoryRepositoryTest | Integration | 3 |
| TaskStatusHistoryServiceTest | Unit | 7 |
| TeamTaskManagerApplicationTests | Integration | 1 |
| **Total** | | **156** |

All 156 backend tests passed, with no failures,
errors or skipped tests.


### Repository Integration Tests

Repository integration tests use a separate PostgreSQL database
named `team_task_manager_test`.

Start PostgreSQL:

```bash
docker compose up -d postgres
```

The test database is created automatically by
`postgres/init/02-create-test-db.sql` when PostgreSQL is
initialized with a new data volume.

For existing volumes created before this script was added,
create the database manually if it does not already exist:

```bash
docker compose exec postgres psql -U ttm_user -d postgres -c "CREATE DATABASE team_task_manager_test;"
```

Flyway applies the required migrations when the test
application context starts.

Repository tests use transactional rollback to prevent
test records from remaining in the database.

### Running the Full Test Suite

Ensure that PostgreSQL is running and the dedicated
test database has been created.

From the backend directory:

Linux/macOS:

```bash
./mvnw clean test -Dspring.profiles.active=test 
```

Windows PowerShell:

```powershell
.\mvnw.cmd clean test "-Dspring.profiles.active=test" 
```

### Testing Scope

- Domain lifecycle and business rules
- Entity and DTO mapping
- Service-layer business logic
- Database persistence, filtering and sorting
- REST API contracts
- Request validation
- Exception handling
- JWT role conversion and unsupported or missing claims
- Endpoint-level role enforcement and deny-by-default behavior
- Task ownership, cross-user access and reassignment
- Assignee eligibility and identity provider failure handling
- Server-side search and ownership restrictions
- Task comment persistence, validation and authorization
- Status history persistence and chronological ordering
- Automatic recording of valid status transitions
- Cascade deletion of comments and status history

`TaskControllerTest` disables security filters to isolate controller
behavior. `SecurityAuthorizationTest` enables the actual security filter
chain and JWT converter, using a mocked decoder and mocked services.
Service unit tests use mocked dependencies to verify business rules and
prevent unauthorized mutations.

Manual authentication verification has been completed
using real access tokens issued by Keycloak.

## Frontend Testing

The Angular frontend includes automated tests using
Vitest and Angular TestBed.

### Test Suite Overview

| Test Suite | Test Cases |
|---|---:|
| App | 2 |
| Header | 6 |
| Task List | 53 |
| Task Table | 16 |
| Task Details | 21 |
| Task Filters | 6 |
| Task Form | 12 |
| Confirm Dialog | 9 |
| Task Status Transitions | 4 |
| API Error Handler | 11 |
| Task Service | 4 |
| Task Comment Service | 2 |
| Task Comments | 10 |
| Task Status History Service | 3 |
| Task Status History | 8 |
| **Total** | **167** |

All 167 frontend tests passed across 15 test files.

### Running Frontend Tests

From the frontend directory:

```bash
npm ci
npm test -- --watch=false
```

### Production Build

```bash
npm run build
```

## Final Verification Results

The backend and frontend regression test suites passed
successfully.

| Verification | Tests Passed | Result |
|---|---:|---|
| Backend Automated Tests | 156/156 | PASS |
| Frontend Automated Tests | 167/167 | PASS |
| **Total Automated Tests** | **323/323** | **PASS** |
| Manual Security E2E Tests | 7/7 | PASS |
| Frontend Production Build | - | PASS |
| Docker Image Builds | - | PASS |
| Docker Persistence Verification | - | PASS |
| Demo Data Initialization | - | PASS |
| Server-side Search Verification | - | PASS |
| Task Comments Verification | - | PASS |
| Status Change History Verification | - | PASS |

All automated tests completed without failures.

Manual testing covered both application roles, task management,
ownership restrictions, filtering, search, comments, status
transitions, status history and overdue task indicators.

## Future Improvements

- Server-side pagination for larger task datasets
- CI/CD pipeline for automated builds and testing
- Browser-based end-to-end testing
- Automated code coverage reporting
- Improved identity lookup and caching
- Centralized logging and monitoring
- HTTPS and production secrets management
- Dependency maintenance and security updates

The application was developed for technical assessment
and local demonstration purposes. Additional configuration
and security hardening would be required for production use.
