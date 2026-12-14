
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

### Planned Features

- Authentication through Keycloak
- Role-based authorization (Assigner and Assignee)
- Task ownership enforcement
- User identity and assignee management
- Angular user interface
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
| Identity Provider | Keycloak (planned) |
| Authentication | OAuth 2.0 / OpenID Connect (planned) |
| Backend Build Tool | Maven |
| Frontend Package Manager | npm |
| Containerization | Docker, Docker Compose |
| Version Control | Git, GitHub |


## Project Structure

```text
team-task-manager/
├── backend/
├── frontend/
├── docker-compose.yml
├── .gitignore
└── README.md
```

- `backend/`: Spring Boot REST API.
- `frontend/`: Angular web application.
- `docker-compose.yml`: Container configuration.
- `.gitignore`: Version control exclusion rules.


## Backend Architecture

The backend follows a package-by-feature structure
with internal architectural layers.

```text
com.northwind.teamtaskmanager/
├── exception/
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

This structure promotes separation of concerns,
maintainability and feature-level cohesion.

PostgreSQL is used for persistent storage,
while Flyway manages version-controlled database
schema migrations.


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

Authentication and role-based access restrictions
will be introduced during the security integration phase.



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
| 404 Not Found | Task does not exist |
| 409 Conflict | Invalid task status transition |



## Prerequisites

For local development:

- JDK 21 or compatible newer version
- Node.js 24
- npm
- Docker and Docker Compose
- Git

The Maven Wrapper is included in the backend project.

## Local Development Setup

### 1. Start PostgreSQL

From the root directory:

```bash
docker compose up -d postgres
```

Verify the container status:

```bash
docker compose ps
```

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

Authentication and authorization tests will be added
during the security integration phase.



## Development Status

The initial project setup and core backend
implementation have been completed.

### Completed

- Development environment and project initialization
- PostgreSQL configuration
- Database schema and Flyway migrations
- Task domain model and persistence layer
- REST API and CRUD operations
- Task lifecycle and filtering
- Request validation and exception handling
- Automated backend tests

### Upcoming

- Keycloak configuration and realm initialization
- OAuth 2.0 / OpenID Connect integration
- Role-based authorization
- Task ownership enforcement
- Angular frontend implementation
- Full Docker Compose deployment
- End-to-end testing and final documentation

The application is currently under development
and is not yet ready for production use.

