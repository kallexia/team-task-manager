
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

## Planned Features

- Task creation, editing and deletion
- Task assignment and reassignment
- Task status and priority management
- Deadline and overdue task tracking
- Task filtering and sorting
- Authentication through Keycloak
- Role-based authorization (Assigner and Assignee)

## Technology Stack

| Component | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4.2.0 |
| Frontend | Angular 21, TypeScript |
| Database | PostgreSQL 17 |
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


## Running Backend Integration Tests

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


## Development Status

The initial project setup has been completed.

Task management functionality, database schema,
Keycloak integration and full Docker Compose deployment
will be implemented in subsequent development phases.
