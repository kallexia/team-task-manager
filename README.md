
# Team Task Manager

## Project Overview

Team Task Manager is an internal web application designed
for Northwind Studio to simplify task assignment,
progress tracking and team collaboration.

The application aims to provide a centralized environment
for managing tasks, monitoring deadlines and controlling
access based on user roles.

This project is currently under development as part of
a technical assessment.


## Features

### Implemented Backend Features

- Task creation, editing and deletion
- Task assignment and reassignment
- Task lifecycle and priority management
- Deadline and overdue task tracking
- Task filtering and sorting
- Request validation and centralized exception handling
- Automated unit and integration tests
- Database schema management through Flyway
- Keycloak authentication infrastructure
- Automatic Keycloak realm import
- OAuth 2.0 Resource Server integration
- JWT signature, issuer, expiration and audience validation
- Keycloak realm role mapping
- Stateless API security and CORS configuration
- Role-based authorization and task ownership enforcement
- Eligible assignee lookup and assignment validation
- Keycloak Admin API integration and batch display name resolution
- Automated authentication, authorization and identity service tests

### Planned Features

- Angular authentication integration
- Angular task management interface
- Full Docker Compose deployment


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


## Project Structure

```text
team-task-manager/
├── backend/
├── frontend/
├── keycloak/
│   └── team-task-manager-realm.json
├── postgres/
│   └── init/
│       └── 01-create-keycloak-db.sql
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

The confidential backend client is configured in the local Keycloak
instance. Synchronizing its configuration and service account permissions
with the realm export, and verifying a fresh import, are pending in the
deployment phase.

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
Assignees cannot supply task-list filters. Assigners can access all tasks
and use the available filters. If both roles are present, assigner
permissions take precedence.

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

The following diagram describes the target browser flow. Angular
integration is planned for Sprint 4; backend security and identity lookup
are already implemented.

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
cover the implemented role and ownership restrictions. Angular integration
and final end-to-end verification remain pending.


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

All allowed operations remain subject to business rules and request validation.

### Filtering and Sorting

For assigners, the task list endpoint supports optional query parameters:

| Parameter | Description |
|---|---|
| `status` | Filter tasks by status |
| `assigneeId` | Filter tasks by assignee |

Both filters can be combined. Assignees receive only their own tasks and
are forbidden from supplying either filter.

Example:

```http
GET /api/tasks?status=TODO&assigneeId=user-001
```

Filtering is performed at the database level.
Tasks are sorted by creation date in descending order.

All task endpoints require a valid OAuth 2.0 bearer access token.

Task responses include assignee and creator IDs together with their
resolved display names. The eligible assignees endpoint returns user ID,
username and display name.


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

PostgreSQL hosts separate databases for the application
and Keycloak.

The Keycloak database is automatically initialized when
a new PostgreSQL data volume is created.

Wait until Keycloak has completed its startup and verify
that the OpenID Connect Discovery Endpoint is accessible
before testing authenticated API requests.

### 2. Start the Backend

For the current local development setup, configure the confidential client
in Keycloak with service accounts enabled and the read-only permissions
listed above. Obtain its client secret from the Keycloak Admin Console and
provide it to the backend process through the environment. Do not commit
real client secrets or include them in the frontend.

| Environment variable | Local default / purpose |
|---|---|
| `KEYCLOAK_SERVER_URL` | `http://localhost:8081` |
| `KEYCLOAK_REALM` | `team-task-manager` |
| `KEYCLOAK_CLIENT_ID` | `team-task-manager-backend` |
| `KEYCLOAK_CLIENT_SECRET` | Required for Admin API calls; no default secret |
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8081/realms/team-task-manager` |
| `KEYCLOAK_JWK_SET_URI` | `http://localhost:8081/realms/team-task-manager/protocol/openid-connect/certs` |
| `KEYCLOAK_AUDIENCE` | `team-task-manager-api` |
| `CORS_ALLOWED_ORIGIN` | `http://localhost:4200` |

In PowerShell, set the secret without typing its value into command history:

```powershell
$credential = Get-Credential -UserName "team-task-manager-backend" -Message "Enter the Keycloak client secret as the password"
$env:KEYCLOAK_CLIENT_SECRET = $credential.GetNetworkCredential().Password
```

Start the backend from the same terminal. Reproducible service account
configuration and full Docker Compose startup are pending Sprint 5.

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
| TaskServiceTest | Unit | 29 |
| TaskControllerTest | MVC Slice | 16 |
| KeycloakJwtAuthenticationConverterTest | Unit | 6 |
| SecurityAuthorizationTest | MVC Security Slice | 15 |
| UserServiceTest | Unit | 12 |
| Application context smoke test | Integration | 1 |
| **Expected total** | | **113** |

The full backend regression test suite has been
successfully executed, with all 113 automated tests
passing and no failures, errors or skipped tests.

### Repository Integration Tests

The repository integration tests use a dedicated PostgreSQL
database to isolate test data from development data.

Start PostgreSQL:

```bash
docker compose up -d postgres
```

Create the test database (required only once per database volume):

```bash
docker compose exec postgres psql -U ttm_user -d team_task_manager -c "CREATE DATABASE team_task_manager_test;"
```

Flyway automatically applies the database migrations when
the test application context starts.

Run the repository integration tests from the backend directory:

```bash
./mvnw -Dtest=TaskRepositoryTest test
```

On Windows PowerShell:

```powershell
.\mvnw.cmd "-Dtest=TaskRepositoryTest" test
```

The tests use transactional rollback to prevent test records
from remaining in the database.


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

`TaskControllerTest` disables security filters to isolate controller
behavior. `SecurityAuthorizationTest` enables the actual security filter
chain and JWT converter, using a mocked decoder and mocked services.
Service unit tests use mocked dependencies to verify business rules and
prevent unauthorized mutations.

Manual authentication verification has been completed
using real access tokens issued by Keycloak.

The targeted authorization and identity tests have passed. Mocked tests
complement, but do not replace, live token validation, Admin API integration
and end-to-end testing. Final end-to-end verification and temporary manual
test data cleanup are planned for Sprint 6.


## Development Status

The initial project setup, core backend implementation
and authentication infrastructure have been completed.

### Completed

- Development environment and project initialization
- PostgreSQL configuration
- Database schema and Flyway migrations
- Task domain model and persistence layer
- REST API and CRUD operations
- Task lifecycle and filtering
- Request validation and exception handling
- Automated backend tests
- Keycloak configuration and realm initialization
- Automatic realm import
- OAuth 2.0 / OpenID Connect integration
- JWT validation and realm role mapping
- Spring Security configuration
- Manual authentication verification
- Backend regression testing (earlier integration stages)
- Role-based authorization and task ownership enforcement
- User identity and eligible assignee lookup
- Automated authorization and assignment validation tests

### Upcoming

- Synchronize confidential client and service account realm configuration
- Verify fresh realm import and reproducible secret provisioning
- Angular authentication integration
- Angular task management interface
- Full Docker Compose deployment
- End-to-end testing and final documentation

The application is currently under development
and is not yet ready for production use.

