Project: ApplyDB backend (Maven, modular monolith, package by feature)
- Java 25, Spring Boot 4.2.0 (Spring Framework 7, Spring Security 7)
- Spring Web MVC, Bean Validation, Actuator, DevTools
- Spring Data JPA / Hibernate, PostgreSQL 18, JSONB
- Flyway: single V1__init_schema.sql; never edit after shared use
- JJWT 0.13.0 (use the current parser/builder API, no deprecated setters)
- Lombok 1.18.48, MapStruct 1.6.3 (Spring component model)
- springdoc-openapi 3.2.1
- Jackson 3 (tools.jackson) for application code
- Tests: JUnit, Spring Security Test, Testcontainers

Rules:
- UUID primary keys, database default uuidv7()
- ddl-auto=validate; @Version on templates and job_applications
- Constructor injection; DTOs at the API boundary, never entities
- Take user ID from the security principal, never from the request
- Refresh tokens: SHA-256 hashed, rotated, grouped by family