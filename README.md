# Task Management

## Introduction

Task Management is a Spring Boot backend for managing users, projects, project members, tasks, comments, labels, notifications, email templates, and system logs. It exposes a REST API secured with Spring Security and JWT, and it uses schema-based request validation for supported endpoints.

## Abbreviations

| Shortcut | Meaning |
| --- | --- |
| API | Application Programming Interface |
| DDL | Data Definition Language |
| DML | Data Manipulation Language |
| DTO | Data Transfer Object |
| ERD | Entity Relationship Diagram |
| JPA | Java Persistence API |
| JWT | JSON Web Token |
| REST | Representational State Transfer |
| SQL | Structured Query Language |
| UI | User Interface |

## Features

- User authentication with JWT-based access and refresh tokens.
- User management, user search, and CSV-based user import.
- Project creation, search, update, and detail access.
- Project member management with role-based access.
- Task management, including task assignment, labeling, and status updates.
- Comment management for task collaboration.
- Label management.
- Notification support with email dispatch via SendGrid.
- Email template management, server-side rendering with Thymeleaf, and caching.
- System log access for operational tracing.
- Announcement dispatching with async processing.
- Swagger/OpenAPI documentation for API exploration.

## Tech Stack

- Java 17
- Spring Boot 3.1.2
- Spring Web
- Spring Security
- Spring Data JPA
- Spring AOP
- Spring Cache (Caffeine)
- Spring Async
- Thymeleaf (email template rendering)
- PostgreSQL
- H2 (test scope)
- JWT with jjwt 0.11.5
- Jakarta Validation
- Lombok
- ModelMapper 3.2.0
- Jackson
- Everit JSON Schema Validator 1.5.1
- SendGrid Java 4.10.2
- Springdoc OpenAPI 2.1.0
- JUnit 5
- Spring Boot Test
- MockMvc
- Mockito
- JaCoCo (code coverage)
- OWASP Dependency Check

## Project Structure

The project follows a layered architecture under the base package `sdc.taskmanagement`:

- `controller` - REST endpoints and HTTP concerns.
- `service` - business logic contracts.
- `service.impl` - service implementations.
- `repository` - data access layer.
- `dto` - request and response models (subpackaged by domain).
- `entity` - JPA entities.
- `common` - shared constants, responses, validation, and error handling.
  - `common.aop` - AOP aspects (schema validation, announcement, email dispatch tracing).
  - `common.constant` - API path and OpenAPI constants.
  - `common.exception` - base error codes, business exception, global handler.
  - `common.response` - standardized API response model.
  - `common.security` - JWT filter, security config, authorization properties.
  - `common.swagger` - reusable Swagger annotation constants.
  - `common.utils` - helper utilities (pagination, sorting, etc.).
  - `common.validation` - JSON Schema and email schema validators.
- `config` - application configuration (cache, async, CORS, SendGrid, OpenAPI).
- `model` - shared domain models, specifications, mappers, and validators.
- `enums` - domain enums and error codes.

### Root Folder Structure

The repository root contains the main application source, documentation, test assets, and database scripts:

- `src/` - application source code and resources (Java, YAML, schemas, templates).
- `database/` - SQL scripts for schema creation and seed data.
- `api-tests/` - Postman collections and environment files.
- `logs/` - runtime log output.
- `.env` - environment variables for development (not committed).
- `.env.sample` - sample environment variables.
- `pom.xml` - Maven build definition.
- `README.md` - project overview and setup guide.

## Prerequisites

The following tools must be installed on your machine before setting up the project:

| Tool | Required Version | Purpose |
| --- | --- | --- |
| Java | **17** (JDK 17) | Application runtime |
| Maven | **3.8+** | Build and dependency management |
| PostgreSQL | **13+** | Primary database |
| Git | Any recent version | Version control |

Additional requirements for specific features:

- **SendGrid account** — required for email delivery (notification, email templates).
- **`.env` file** — required for local environment overrides (see [Environment Variables](#environment-variables) section for the full list).

## Database Setup

The application uses PostgreSQL by default.

Default datasource settings from `application.yml`:

- Driver: `org.postgresql.Driver`
- URL: `jdbc:postgresql://localhost:5432/Task_Management`
- Username: `postgres`
- Password: `123456`

Create a database named `Task_Management` (or a name of your choice) in your local PostgreSQL instance, then update the datasource values through environment variables or a local `.env` file.

The repository includes ready-to-use database scripts under the `database` folder:

- `database/Task_Management_DDL.sql` — schema creation (tables, constraints, indexes).
- `database/Task_Management_DML.sql` — initial seed data.

Use the DDL script first, then apply the DML script.

### How to Import the Scripts

You can import the scripts with a PostgreSQL client such as `psql`, pgAdmin, or any SQL editor that connects to your local database.

Example using `psql`:

```bash
psql -U postgres -d Task_Management -f database/Task_Management_DDL.sql
psql -U postgres -d Task_Management -f database/Task_Management_DML.sql
```

If you use pgAdmin, open the target database, run `Task_Management_DDL.sql` first, then execute `Task_Management_DML.sql`.

### ERD

<p align="center">
	<img src="database/ERD.svg" alt="Entity Relationship Diagram" />
</p>

<p align="center"><em>Figure: Entity relationship diagram for the Task Management database schema.</em></p>

## Environment Variables

The application loads configuration from `application.yml`, `application-security.yml`, and optionally from local `.env[.properties]` files. Use `.env` for local overrides — it is accepted and not committed to source control.

| Variable | Default | Purpose |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | Server port |
| `SPRING_DATASOURCE_DRIVER` | `org.postgresql.Driver` | JDBC driver class |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/Task_Management` | Database URL |
| `SPRING_DATASOURCE_USERNAME` | `postgres` | Database username |
| `SPRING_DATASOURCE_PASSWORD` | `123456` | Database password |
| `SPRING_JPA_SHOW_SQL` | `true` | SQL logging flag |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | `validate` | Hibernate DDL mode |
| `SPRING_JPA_HIBERNATE_DIALECT` | `org.hibernate.dialect.PostgreSQLDialect` | Hibernate dialect |
| `SPRING_JPA_USE_JDBC_METADATA_DEFAULTS` | `false` | Hibernate metadata lookup flag |
| `SPRING_JPA_OPEN_IN_VIEW` | `true` | Open session in view flag |
| `LOGGING_FILE_PATH` | empty | File log output path |
| `JWT_ACCESS_SECRET` | required | Access-token signing secret |
| `JWT_ACCESS_EXPIRES_IN` | required | Access-token lifetime |
| `JWT_REFRESH_SECRET` | required | Refresh-token signing secret |
| `JWT_REFRESH_EXPIRES_IN` | required | Refresh-token lifetime |
| `SENDGRID_API_KEY` | required | SendGrid API key |
| `SENDGRID_FROM_EMAIL` | required | Sender email address |
| `SENDGRID_FROM_NAME` | `Task Management` | Sender display name |
| `EMAIL_TEMPLATE_USE_CACHE` | `false` | Enable email template caching (Caffeine) |

Secrets and delivery settings should be provided locally and not committed to source control.

## Step-by-Step Setup Guide

### Step 1 — Install Required Software

Make sure the following tools are installed on your machine:

| Tool | Version | Verification Command |
| --- | --- | --- |
| **Java (JDK)** | 17 | `java -version` |
| **Maven** | 3.8+ | `mvn -version` |
| **PostgreSQL** | 13+ | `psql --version` |
| **Git** | any | `git --version` |

### Step 2 — Clone the Repository

```bash
git clone https://gitsdc.tma.com.vn/backen/task-management.git
cd task-management
```

### Step 3 — Create the PostgreSQL Database

Start your PostgreSQL service, then create the database:

```bash
psql -U postgres -c "CREATE DATABASE Task_Management;"
```

Alternatively, use pgAdmin or any PostgreSQL GUI to create a database named `Task_Management`.

### Step 4 — Import Database Schema and Seed Data

Run the DDL script to create all tables, constraints, and indexes:

```bash
psql -U postgres -d Task_Management -f database/Task_Management_DDL.sql
```

Then import the seed data:

```bash
psql -U postgres -d Task_Management -f database/Task_Management_DML.sql
```

> If you use a different database name, replace `Task_Management` in the commands above and update the datasource settings in Step 5.

### Step 5 — Configure Environment Variables

The application loads configuration from `application.yml`, `application-security.yml`, and optionally from local `.env[.properties]` files.

**Option A — Using `.env` (recommended for local development)**

Copy or create a `.env` file in the project root with the following content.
This file is ignored by Git (`.gitignore` already excludes it).

```properties
# Server
SERVER_PORT=8080

# PostgreSQL Datasource
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/Task_Management
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=123456

# JPA / Hibernate
SPRING_JPA_SHOW_SQL=true
SPRING_JPA_HIBERNATE_DDL_AUTO=validate

# JWT
JWT_ACCESS_SECRET=your-access-secret-here
JWT_ACCESS_EXPIRES_IN=3600000
JWT_REFRESH_SECRET=your-refresh-secret-here
JWT_REFRESH_EXPIRES_IN=86400000

# SendGrid (optional — omit if you don't need email delivery)
SENDGRID_API_KEY=your-sendgrid-api-key
SENDGRID_FROM_EMAIL=your-verified-sender@example.com
SENDGRID_FROM_NAME=Task Management App

# Email Template Cache
EMAIL_TEMPLATE_USE_CACHE=false
```

**Option B — Using System Environment Variables**

Set each variable as an OS-level environment variable instead of using a file.

> **Important:** `JWT_ACCESS_SECRET` and `JWT_REFRESH_SECRET` must be set to a secure value in production. The example values above are for local development only.

### Step 6 — Build the Project

```bash
mvn clean compile
```

This compiles the source code and downloads all required dependencies. A successful build produces a `BUILD SUCCESS` message with no errors.

To package the application as a runnable JAR:

```bash
mvn clean package
```

The JAR file is created at `target/task-management-1.0.jar`.

### Step 7 — Run the Application

**Option A — Run with Maven (development):**

```bash
mvn spring-boot:run
```

**Option B — Run the packaged JAR:**

```bash
java -jar target/task-management-1.0.jar
```

The server starts on port `8080` by default (overridable via `SERVER_PORT`).

Verify the application is running by visiting:

- **Health check:** [http://localhost:8080/](http://localhost:8080/)
- **Swagger UI:** [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)

### Step 8 — Run Tests

```bash
# Run only unit tests (fast)
mvn clean test

# Run all tests
mvn clean verify
```

After tests complete, open the JaCoCo coverage report at `target/site/jacoco/index.html`.


### Integration Tests with newman
**Step 1**: Move to folder `06_IT/prepare_data` </br>
**Step 2**: Run `Task_Management_DML_For_Test.sql` for import data for test </br>
**Step 3**: Move to `06_IT/postman_collections` folder </br>
**Step 4**: Open terminal and run: </br>
```bash
# Install newman lib
npm install

# Run javascript code to run newman automatically
node run-test.js
```
**Step 5**: Open folder `newman-reports` to see the newman results.

## API Documentation

The project includes Springdoc OpenAPI support. After the application starts, open the Swagger UI to explore endpoints and request contracts.

- Swagger UI: `/swagger-ui/index.html`
- OpenAPI docs: `/v3/api-docs`

## Notes

- Authentication routes under `/api/v1/auth/**` are publicly accessible.
- Other API routes require authentication, and several routes also enforce role-based access rules defined in `application-security.yml`.
- Swagger UI and OpenAPI docs are publicly accessible.
- Role-based access rules are centralized in `application-security.yml` (e.g., `/api/v1/emails/**`, `/api/v1/email-templates/**`, `/api/v1/systemLogs/**` require `ADMIN`; `/api/v1/tasks/**`, `/api/v1/users/**`, `/api/v1/projects/**` allow `USER` and `ADMIN`).
- Request validation for supported APIs is schema-based and uses JSON Schema files under `src/main/resources/schemas`. Bean Validation (`@Valid`, `@NotNull`) is avoided for request-contract validation in new code.
- The frontend CORS origin is currently configured for `http://localhost:5173` in the application entry point.
- Email templates are rendered server-side with Thymeleaf and can be optionally cached using Caffeine (controlled by `EMAIL_TEMPLATE_USE_CACHE`).
- If you change API contracts, update the matching JSON schema files and any API test artifacts.
