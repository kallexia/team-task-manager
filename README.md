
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

### Planned Features

- Complete role-based authorization (Assigner and Assignee)
- Task ownership enforcement
- User identity and assignee management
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
└── task/
    ├── controller/
    ├── dto/
    ├── entity/
    ├── enums/
    ├── mapper/
    ├── repository/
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
| Client Type | Public |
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

The Angular authentication integration and task ownership
enforcement are pending implementation.


## REST API

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/tasks` | Retrieve tasks |
| GET | `/api/tasks/{id}` | Retrieve a specific task |
| POST | `/api/tasks` | Create a task |
| PUT | `/api/tasks/{id}` | Update a task |
| DELETE | `/api/tasks/{id}` | Delete a task |
| PATCH | `/api/tasks/{id}/status` | Update task status |

### Filtering and Sorting

The task list endpoint supports optional query parameters:

| Parameter | Description |
|---|---|
| `status` | Filter tasks by status |
| `assigneeId` | Filter tasks by assignee |

Both filters can be combined.

Example:

```http
GET /api/tasks?status=TODO&assigneeId=user-001
```

Filtering is performed at the database level.
Tasks are sorted by creation date in descending order.

All task endpoints require a valid OAuth 2.0 bearer access token.

At the current implementation stage, access to task endpoints
is restricted to users with the assigner role.

Assignee-specific permissions and task ownership enforcement
will be introduced during the authorization implementation phase.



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
| 400 Bad Request | Invalid request data or parameters |
| 401 Unauthorized | Missing or invalid access token |
| 403 Forbidden | Insufficient permissions to access the resource |
| 404 Not Found | Task does not exist |
| 409 Conflict | Invalid task status transition |

Authentication and authorization failures are handled
by Spring Security independently of the application's
centralized exception handler.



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
| TaskMapperTest | Unit | 7 |
| TaskServiceTest | Unit | 12 |
| TaskControllerTest | MVC Slice | 16 |
| **Total** | | **61** |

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

Security filters are disabled exclusively in the
current MVC slice tests to isolate controller behavior.

Manual authentication verification has been completed
using real access tokens issued by Keycloak.

The full backend regression test suite has been
successfully executed following the security integration.

Dedicated automated authorization and task ownership
tests will be added during the authorization phase.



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
- Backend regression testing

### Upcoming

- Complete role-based authorization
- Task ownership enforcement
- User identity and assignee lookup
- Automated authorization tests
- Angular authentication integration
- Angular task management interface
- Full Docker Compose deployment
- End-to-end testing and final documentation

The application is currently under development
and is not yet ready for production use.

