# ApplyDB

**Every Application. One Journey.**

ApplyDB is a job application tracking system designed to help developers and job seekers organize, manage, and track their job search journey from a single platform.

Instead of maintaining scattered spreadsheets or notes, ApplyDB provides a centralized place to record job applications, monitor application progress, manage interviews, and keep track of career opportunities.

---

## Features

### Planned Features

- **Job Application Management** — Create, update, view, and delete job applications.
- **Application Status Tracking** — Track applications through different stages, such as Applied, Reviewing, Interview, Offered, Rejected, and Withdrawn.
- **Company Management** — Maintain information about companies and their job opportunities.
- **Interview Management** — Record interview schedules, rounds, feedback, and notes.
- **Follow-up Management** — Keep track of follow-up dates and application deadlines.
- **Dashboard & Analytics** — Get an overview of applications, interview progress, success rates, and other statistics.
- **Authentication & Authorization** — Secure user accounts and protect personal application data.

---

## Technology Stack

### Backend

| Technology | Purpose |
|---|---|
| Java 25 | Primary programming language |
| Spring Boot 4.2.x | Backend application framework |
| Spring Security | Authentication and authorization |
| Spring Data JPA | Database access and ORM |
| Hibernate | Object-relational mapping |
| MapStruct | DTO and entity mapping |
| Lombok | Boilerplate code reduction |
| Jakarta Validation | Request validation |
| Springdoc OpenAPI | API documentation |

### Database & Migration

| Technology | Purpose |
|---|---|
| PostgreSQL | Relational database |
| Flyway | Database schema versioning and migration |

### Development & Testing

| Technology | Purpose |
|---|---|
| Maven | Dependency and build management |
| Spring Boot DevTools | Development productivity |
| Spring Boot Actuator | Application monitoring |
| JUnit 5 | Unit testing |
| Mockito | Mocking and isolated testing |

---

## Project Architecture

ApplyDB follows a layered architecture to maintain separation of concerns and make the application easier to maintain and extend.

```text
applydb-backend/
│
├── src/
│   ├── main/
│   │   ├── java/com/applydb/
│   │   │   ├── config/
│   │   │   ├── security/
│   │   │   ├── common/
│   │   │   ├── exception/
│   │   │   │
│   │   │   ├── auth/
│   │   │   ├── user/
│   │   │   ├── company/
│   │   │   ├── application/
│   │   │   ├── interview/
│   │   │   ├── followup/
│   │   │   └── dashboard/
│   │   │
│   │   └── resources/
│   │       ├── db/
│   │       │   └── migration/
│   │       └── application.yml
│   │
│   └── test/
│
├── pom.xml
└── README.md
```

Each feature module will contain its own controllers, services, repositories, DTOs, entities, and mappers where appropriate.

---

## Database Management

ApplyDB uses PostgreSQL as its primary database.

Flyway is responsible for managing database schema changes through version-controlled SQL migration files.

Migration files are maintained in:

```text
src/main/resources/db/migration/
```

Example:

```text
V1__create_users_table.sql
V2__create_companies_table.sql
V3__create_applications_table.sql
```

Hibernate schema management will use:

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: validate
```

This ensures that Hibernate validates the database schema without automatically modifying it.

---

## Getting Started

### Prerequisites

Make sure you have the following installed:

- Java Development Kit (JDK) 25
- Maven
- PostgreSQL
- Git

### 1. Clone the Repository

```bash
git clone <repository-url>
```

Navigate to the project directory:

```bash
cd applydb-backend
```

### 2. Configure Environment Variables

Configure your PostgreSQL database connection using environment variables.

Example:

```env
DB_URL=jdbc:postgresql://localhost:5432/applydb
DB_USERNAME=postgres
DB_PASSWORD=your_password
```

### 3. Run the Application

Using Maven:

```bash
./mvnw spring-boot:run
```

On Windows:

```bash
mvnw.cmd spring-boot:run
```

The application will start on:

```text
http://localhost:8080
```

---

## API Documentation

ApplyDB uses OpenAPI and Swagger UI for API documentation.

Once the application is running, access:

```text
http://localhost:8080/swagger-ui/index.html
```

OpenAPI specification:

```text
http://localhost:8080/v3/api-docs
```

---

## Development Roadmap

- [ ] Project initialization and configuration
- [ ] PostgreSQL integration
- [ ] Flyway database migrations
- [ ] User registration and authentication
- [ ] JWT-based security
- [ ] User profile management
- [ ] Company management
- [ ] Job application CRUD
- [ ] Application status management
- [ ] Interview management
- [ ] Follow-up and reminder management
- [ ] Dashboard and analytics
- [ ] Unit and integration testing
- [ ] API documentation
- [ ] Frontend integration
- [ ] Deployment

---

## Project Repositories

ApplyDB is organized into separate repositories to keep the backend and frontend independently maintainable.

| Repository | Description |
|---|---|
| applydb-backend | Spring Boot REST API |
| applydb-frontend | Frontend application |
| applydb-docs | Project documentation |

---

## License

This project is currently under development.

License details will be added later.

---

**ApplyDB — Every Application. One Journey.**