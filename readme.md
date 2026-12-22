# ApplyDB

**ApplyDB** is a customizable job application management system that helps users organize, track, and manage their job applications in one place.

Users can create reusable templates with custom fields, use those templates to create job application records, and independently customize each record without affecting the original template or other records.

ApplyDB aims to provide a flexible alternative to spreadsheets and traditional job application trackers.

---

## Table of Contents

- [Features](#features)
- [Technology Stack](#technology-stack)
- [Architecture](#architecture)
- [Database Design](#database-design)
- [Core Concepts](#core-concepts)
- [Application Workflow](#application-workflow)
- [Supported Field Types](#supported-field-types)
- [Authentication and Token Management](#authentication-and-token-management)
- [File and Image Storage](#file-and-image-storage)
- [Data Management Rules](#data-management-rules)
- [Development Setup](#development-setup)
- [Database Migration](#database-migration)
- [Project Status](#project-status)
- [Documentation](#documentation)
- [Future Improvements](#future-improvements)

---

## Features

### 1. User Management

- User registration and login.
- Google sign-in (OAuth2).
- Secure password hashing.
- User profile management.
- Profile picture upload and management.
- User-specific data management.
- Authentication and authorization using Spring Security.
- JWT-based authentication.
- Refresh token rotation and revocation.

### 2. Template Management

Users can create reusable templates for different types of job applications.

Features include:

- Create multiple templates.
- Give each template a custom name and description.
- Add custom fields.
- Rename and delete fields.
- Reorder fields.
- Hide and restore fields.
- Configure required and optional fields.
- Define field types and additional configurations.
- Reuse templates for multiple job applications.

### 3. Job Application Management

- Create job applications using a selected template.
- Store application information dynamically.
- View and manage individual application records.
- Edit application details.
- Customize fields within individual application records.
- Add or remove fields from individual records.
- Rename individual application fields.
- Maintain independent data for every application.
- Attach files such as resumes to application fields.

### 4. Independent Application Structure

Application records are independent of their original templates.

When a user creates an application using a template, ApplyDB saves a copy of the template's field definitions.

After creation:

- Changes to the original template do not affect existing applications.
- Adding a field to a template does not add it to existing applications.
- Removing a field from a template does not remove it from existing applications.
- Renaming a template field does not rename fields in existing applications.
- Users can independently customize the fields of each application.

### 5. Dynamic Form Generation

- Generate forms dynamically based on template definitions.
- Generate forms using an individual application's saved field definitions when editing an existing record.
- Validate submitted values against the relevant field definitions.
- Support required and optional fields.
- Support different field types and configurations.

### 6. Flexible Data Storage

- Store template definitions using PostgreSQL JSONB.
- Store individual application field definitions using JSONB.
- Store submitted application values using JSONB.
- Support file fields such as resumes, stored privately in Cloudinary.
- Avoid database schema changes when users add or remove custom fields.

### 7. Dashboard

- Totals for applications and templates.
- Applications per status, with in-progress and offer counts.

---

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 25 | Programming language |
| Spring Boot 4.2.0 | Backend framework |
| Spring Data JPA | Database access |
| Spring Security | Authentication and authorization |
| Spring Security OAuth2 Client | Google sign-in |
| PostgreSQL 18 | Primary database |
| JSONB | Dynamic data storage |
| Flyway | Database migration |
| Lombok | Reduce boilerplate code |
| MapStruct | Object mapping |
| JJWT | JWT-based authentication |
| SpringDoc OpenAPI | API documentation |
| Spring Boot Actuator | Application monitoring |
| Cloudinary (`cloudinary-http5`) | Private file storage |

---

## Architecture

ApplyDB follows a **Modular Monolith Architecture** with feature-based package organization.

Each business module owns its related business logic and persistence operations.

### Package Structure

```text
com.applyDB
│
├── common
│   └── exception
│
├── config
│   └── security
│
├── infrastructure
│   ├── security
│   └── storage
│       └── cloudinary
│
└── module
    │
    ├── auth
    │   ├── controller
    │   ├── service
    │   ├── oauth
    │   ├── repository
    │   ├── entity
    │   ├── exception
    │   └── dto
    │
    ├── user
    │   ├── controller
    │   ├── service
    │   ├── repository
    │   ├── entity
    │   ├── mapper
    │   ├── exception
    │   └── dto
    │
    ├── template
    │   ├── controller
    │   ├── service
    │   ├── repository
    │   ├── entity
    │   ├── mapper
    │   ├── exception
    │   └── dto
    │
    ├── application
    │   ├── controller
    │   ├── service
    │   ├── repository
    │   ├── entity
    │   ├── mapper
    │   ├── exception
    │   └── dto
    │
    ├── file
    │   ├── controller
    │   ├── service
    │   ├── repository
    │   ├── entity
    │   ├── exception
    │   └── dto
    │
    ├── dashboard
    │   ├── controller
    │   ├── service
    │   └── dto
    │
    └── refreshtoken
        ├── service
        ├── repository
        ├── entity
        ├── exception
        └── dto
```

The package structure may evolve as the project grows.

### Architecture Principles

- Organize code by business feature rather than global technical layers.
- Keep business logic inside its respective module.
- Avoid direct access to another module's repositories or entities.
- Modules talk to each other only through their services, and pass DTOs, never entities.
- Use module-facing services or interfaces for communication between modules.
- Keep shared utilities and configurations in appropriate shared packages.
- Keep Cloudinary behind the `FileStorage` interface in `infrastructure/storage`. Only `CloudinaryFileStorage` knows Cloudinary.
- A module that only combines data from others (`dashboard`) has no entities or repositories of its own.

---

## Database Design

ApplyDB uses PostgreSQL as its primary database.

The database design consists of seven tables:

1. `users`
2. `user_oauth_accounts`
3. `templates`
4. `job_applications`
5. `refresh_tokens`
6. `application_counters`
7. `stored_files`

The design combines relational data with JSONB to support user-defined templates and dynamic application records.

### 1. users

Stores user account and profile information.

| Column | Description |
|---|---|
| id | Unique user identifier |
| name | User's full name |
| email | User's email address; unique, case-insensitive |
| password | Hashed password. Null for users who only sign in with Google |
| profile_picture | Cloudinary image URL |
| profile_picture_public_id | Cloudinary public ID for image management |
| is_enabled | Indicates whether the account is enabled |
| created_at | Account creation timestamp |
| updated_at | Last update timestamp |

Profile pictures are optional. The two profile picture columns exist but are not used yet.

### 2. user_oauth_accounts

Links a user to an external sign-in provider such as Google.

| Column | Description |
|---|---|
| id | Unique identifier |
| user_id | The linked user |
| provider | Provider name, for example `google` |
| provider_user_id | The provider's own user ID (`sub`); unique per provider |
| created_at | Link creation timestamp |

### 3. templates

Stores reusable templates created by users.

Each template contains a JSONB structure defining its fields and configurations.

| Column | Description |
|---|---|
| id | Unique template identifier |
| user_id | Owner of the template |
| name | Template name |
| description | Template description |
| structure | JSONB containing field definitions |
| is_default | Indicates whether this is the default template |
| is_deleted | Soft-delete status |
| version | Optimistic locking counter |
| created_at | Creation timestamp |
| updated_at | Last update timestamp |

#### Example Template Structure

```json
{
  "fields": [
    { "id": "f101", "name": "Company Name", "type": "TEXT", "required": true, "maxLength": 200 },
    { "id": "f102", "name": "Position", "type": "TEXT", "required": true },
    { "id": "f103", "name": "Salary", "type": "NUMBER", "required": false, "min": 0 },
    { "id": "f104", "name": "Resume", "type": "FILE", "required": false }
  ]
}
```

Each field has a stable identifier. Field names can change without changing their identifiers.

### 4. job_applications

Stores individual job application records.

Each record contains its own copy of the field definitions and its submitted values.

| Column | Description |
|---|---|
| id | Unique application identifier |
| user_id | Owner of the application |
| template_id | Original template identifier |
| app_index | Per-user sequence number, shown as `index`; unique with `user_id`, never reused |
| company | Company name |
| position | Position title |
| applied_date | Date of the application |
| status | `APPLIED`, `ASSESSMENT`, `INTERVIEW`, `OFFER` or `REJECTED` |
| notes | Free-text notes, optional |
| schema_snapshot | JSONB copy of the template's name and field definitions, with the capture time |
| data | JSONB containing submitted field values |
| version | Optimistic locking counter |
| created_at | Creation timestamp |
| updated_at | Last update timestamp |

The template must belong to the same user as the application. The database enforces this with a composite foreign key.

#### Example Schema Snapshot

When a user creates an application using a template, its name and field definitions are copied into `schema_snapshot`. The template's ID stays in the `template_id` column.

```json
{
  "templateName": "Software Engineer",
  "capturedAt": "2026-12-21T08:38:00.920Z",
  "fields": [
    { "id": "f101", "name": "Company Name", "type": "TEXT", "required": true, "maxLength": 200 },
    { "id": "f102", "name": "Position", "type": "TEXT", "required": true },
    { "id": "f103", "name": "Salary", "type": "NUMBER", "required": false, "min": 0 },
    { "id": "f104", "name": "Resume", "type": "FILE", "required": false }
  ]
}
```

`capturedAt` is an ISO-8601 string, because Hibernate's JSON mapper cannot write `java.time` types.

#### Example Application Data

Actual values are stored separately in the `data` JSONB column.

```json
{
  "f101": "Google",
  "f102": "Software Engineer",
  "f103": 80000,
  "f104": {
    "id": "0192f0d4-...",
    "name": "resume.pdf",
    "size": 48213,
    "mimeType": "application/pdf"
  }
}
```

The field IDs connect application values to their corresponding field definitions. Every field of the snapshot always has an entry, with an empty value (`""`, `false`, `[]` or `null`) when nothing was entered. A file value holds only the file's ID and description. The download link is added when the application is returned.

### 5. refresh_tokens

Stores refresh token sessions and supports refresh token family management.

A token family represents a chain of refresh tokens belonging to one authenticated session.

| Column | Description |
|---|---|
| id | Unique refresh token record identifier |
| user_id | Owner of the token |
| token_hash | SHA-256 hash of the refresh token |
| family_id | Identifier shared by tokens in the same token family |
| expires_at | Token expiration timestamp |
| revoked_at | Timestamp when the token was revoked |
| replaced_by | ID of the replacement refresh token |
| created_at | Token creation timestamp |

#### Refresh Token Family System

ApplyDB uses refresh token rotation.

The basic process:

1. A user logs in.
2. The backend generates an access token and a refresh token.
3. The refresh token is stored securely as a hash in the database.
4. When the access token expires, the client sends the refresh token.
5. The backend validates the refresh token.
6. The old refresh token is revoked.
7. A new refresh token is generated and associated with the same token family.
8. The replacement token is stored in the database.

Example:

```text
Login
  |
  v
Refresh Token A (Family: F1)
  |
  | Refresh
  v
Refresh Token B (Family: F1)
  |
  | Refresh
  v
Refresh Token C (Family: F1)
```

If an already-rotated refresh token is reused, the backend detects potential token theft and revokes the affected token family.

Additional rules:

- Store refresh tokens as hashes, not plaintext.
- Generate a new refresh token during every successful rotation.
- Revoke tokens on logout.
- Revoke the relevant token family when reuse is detected.
- Enforce token expiration.
- Support multiple authenticated sessions for the same user through separate token families.

### 6. application_counters

Hands out the per-user application index (`app_index`).

| Column | Description |
|---|---|
| user_id | The user. One row per user |
| last_index | The last index handed out |

The counter only goes up, so the index of a deleted application is never reused. It is increased with a single atomic statement, so two creates at the same time never get the same number.

### 7. stored_files

One row per uploaded file. The bytes are in Cloudinary.

| Column | Description |
|---|---|
| id | Unique file identifier |
| user_id | Owner of the file |
| application_id | The application the file is attached to. Null while unattached |
| storage_key | Where the file is stored. Unique, never sent to the client |
| original_name | The name the user uploaded |
| mime_type | The type derived from the extension |
| size_bytes | The size in bytes |
| status | `PENDING` (uploaded, not attached), `ATTACHED` or `DELETING` |
| created_at | Upload timestamp |

---

## Core Concepts

### 1. Templates Are Reusable Blueprints

A template is only a starting point for creating new application records.

Users can modify templates whenever they want.

Template modifications only affect applications created afterward.

### 2. Application Records Are Independent

When an application is created, its template definition is copied into its own `schema_snapshot`.

After that, the application record becomes independent of the original template.

For example:

A user creates a template named `Software Engineer`.

They create two applications:

- Google
- Amazon

Both applications initially use the same template.

However, each has its own schema snapshot and application data.

```text
Software Engineer Template
          |
          |
     Create Applications
          |
     +----+----+
     |         |
     v         v
  Google     Amazon
     |         |
     v         v
 Independent Independent
  Schema      Schema
  Snapshot    Snapshot
```

Changing the template does not affect either application.

Changing Google's fields does not affect Amazon.

### 3. Individual Application Customization

Users can customize the structure of each application independently.

For example, the Google application may originally contain:

| Field | Value |
|---|---|
| Company Name | Google |
| Position | Software Engineer |
| Salary | 80000 |
| Resume | resume-v1.pdf |

The user can then:

- Rename `Salary` to `Expected Salary`.
- Delete the `Resume` field.
- Add a new field called `Recruiter Name`.
- Reorder existing fields.
- Update individual field values.

These changes affect only the Google application.

The original template and Amazon application remain unchanged.

### 4. Stable Field Identifiers

Every field must have a unique, stable identifier.

For example:

```json
{
  "id": "f103",
  "name": "Salary",
  "type": "NUMBER"
}
```

If the user renames `Salary` to `Expected Salary`, the field ID remains `f103`.

The stored application value remains:

```json
{
  "f103": 80000
}
```

This prevents field renaming from breaking existing application data.

---

## Application Workflow

The main workflow of ApplyDB is:

1. A user registers and logs in, with a password or with Google.
2. The user creates a custom template.
3. The user defines fields and their configurations.
4. The user selects a template to create a job application.
5. ApplyDB copies the template's field definitions into the application's `schema_snapshot`.
6. ApplyDB generates a dynamic form using those field definitions.
7. The user enters the application information. A file is uploaded as soon as it is chosen.
8. The backend validates the submitted values.
9. The application schema snapshot and submitted values are saved in PostgreSQL, and the chosen files are attached to the application.
10. The user can later edit the application independently of its original template.

---

## Supported Field Types

The initial field types include:

| Field Type | Description |
|---|---|
| TEXT | Single-line text |
| TEXTAREA | Multi-line text |
| NUMBER | Numeric values |
| DATE | Date values |
| BOOLEAN | True/false values |
| SELECT | Single selection |
| MULTI_SELECT | Multiple selections |
| URL | Website or URL |
| FILE | File attachment |

Field definitions may also have:

- `required`
- `placeholder`
- `maxLength` (TEXT, TEXTAREA)
- `min` and `max` (NUMBER)
- `options` (SELECT, MULTI_SELECT), a list of `{ "id": "...", "label": "..." }`

Select values are stored as option IDs, not labels. See `template.md` for the template rules and `application.md` for how values are validated.

---

## Authentication and Token Management

ApplyDB uses Spring Security and JWT-based authentication.

### Access Token

- Short-lived token (15 minutes).
- Used to authenticate API requests.
- Sent through the Authorization header.
- Validated by the Spring Security authentication filter.
- Returned in the response body.

### Refresh Token

- Longer-lived token (7 days).
- Used to obtain a new access token.
- Rotated after successful use.
- Stored as a hash in the database.
- Associated with a token family.
- Sent to the browser in an `HttpOnly`, `SameSite=Lax` cookie, never in a response body.

### Token Family Security

Token families help detect refresh token reuse.

If an old refresh token is used after it has already been rotated, ApplyDB identifies the affected family and revokes its active tokens.

This helps protect authenticated sessions against refresh token theft and replay.

### Google Sign-In

Users can sign in with Google. Identity is Google's user ID, not the email.

- A first-time Google user gets an account with no password.
- A Google sign-in is never linked to an existing account with the same email, because emails are not verified at registration.
- After sign-in the browser is redirected to the frontend, which calls `POST /api/v1/auth/refresh` to get an access token.

See `SECURITY.md` for the full flow and configuration.

---

## File and Image Storage

ApplyDB uses **Cloudinary** for external file storage. Only application files are built so far. Profile pictures will use the same storage code later.

### Application File Attachments

Files are private. They are uploaded to Cloudinary as `raw` assets with the `authenticated` delivery type, so there is no public URL.

How a file travels:

1. The browser uploads the file with `POST /api/v1/files`. The backend checks the type, the content and the size, stores the bytes in Cloudinary, and saves one row in `stored_files`.
2. The form saves the application with the file's ID as the field value.
3. The backend attaches the file to the application. Files that are replaced, removed or belong to a deleted application are marked for deletion.
4. A scheduled job removes those files, and uploads that were never attached, from Cloudinary.
5. Whenever an application is returned, the backend adds a freshly signed download link to each file. The link works for 30 minutes and is never stored.

Allowed types are PDF, DOC, DOCX, TXT, PNG, JPG, JPEG and WEBP, up to 5 MB. See `file.md` for the details.

The application's JSONB keeps only `{ id, name, size, mimeType }` for a file.

### Profile Pictures

The `users` table has two columns for them (`profile_picture`, `profile_picture_public_id`). Uploading and showing profile pictures is not built yet.

### Storage Rules

- Store only Cloudinary references in PostgreSQL, and only in `stored_files`.
- Never store file bytes in the database or inside JSONB.
- Never expose a public Cloudinary URL or a storage key. Access is through signed, expiring links created by the backend.
- Validate file types, content and sizes on the backend.
- Keep uploaded files associated with the appropriate user and application.
- Delete Cloudinary assets when users remove or replace them, or delete the application.
- Keep Cloudinary credentials in environment variables or secure application configuration.

---

## Data Management Rules

These rules are fundamental to ApplyDB's data integrity.

| User Action | Expected Behavior |
|---|---|
| Edit a template | Only the template changes |
| Add a template field | Only future applications use the new field |
| Delete a template field | Existing applications retain the field |
| Rename a template field | Existing applications retain their original field name |
| Reorder template fields | Existing applications retain their original order |
| Delete a template | Existing applications remain accessible |
| Rename an application field | Only that application changes |
| Delete an application field | Only that application's field and value are removed. A file in that field is deleted |
| Add an application field | Only that application receives the new field |
| Reorder application fields | Only that application's field order changes |
| Edit an application value | Only that application's value changes |
| Replace or remove an attached file | The old file is deleted from storage |
| Delete an application | The application is removed permanently, its files are deleted, and its index is never reused |
| Update a profile picture | Only the user's profile picture changes |
| Logout | The relevant refresh token family is revoked |

### Important Validation Rules

- The backend must validate submitted data against the relevant schema.
- Required fields must contain valid values.
- Field values must match their declared types.
- SELECT and MULTI_SELECT values must be IDs of configured options.
- FILE values must be IDs of files the user uploaded and that no other application uses.
- Field IDs must be unique within their respective schemas.
- Users must only access their own templates, application records and files.
- The backend must derive the authenticated user's ID from the Spring Security principal rather than trusting a frontend-supplied `user_id`.

---

## Development Setup

### Prerequisites

- Java 25
- PostgreSQL 18
- Maven
- Git
- Cloudinary account
- Google Cloud project with an OAuth client (for Google sign-in)

### Clone the Repository

```bash
git clone <repository-url>
cd ApplyDB
```

### Configure the Database

Create a PostgreSQL database for ApplyDB.

Configure the database connection in your application configuration.

Example:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/applydb
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
```

### Configure Security

Add the following environment variables:

```env
JWT_SECRET=            # openssl rand -base64 32
FRONTEND_URL=http://localhost:5173
COOKIE_SECURE=false    # local HTTP only
GOOGLE_CLIENT_ID=
GOOGLE_CLIENT_SECRET=
```

In Google Cloud Console, add `http://localhost:8080/login/oauth2/code/google` as an authorized redirect URI of your OAuth client.

### Configure Cloudinary

Add the following environment variables:

```env
CLOUDINARY_CLOUD_NAME=your_cloud_name
CLOUDINARY_API_KEY=your_api_key
CLOUDINARY_API_SECRET=your_api_secret
```

Never commit credentials or secrets to the repository.

File limits, link lifetime and cleanup timing are in `application.yml` under `app.files` and `spring.servlet.multipart`. See `file.md`.

### Run the Application

Linux/macOS:

```bash
./mvnw spring-boot:run
```

Windows:

```bash
mvnw.cmd spring-boot:run
```

---

## Database Migration

ApplyDB uses Flyway to manage database schema changes.

Migration files are maintained in:

```text
src/main/resources/db/migration/
```

Current migrations:

```text
V1__init_schema.sql
V2__oauth_accounts.sql
V3__application_columns.sql
V4__stored_files.sql
```

Never edit a migration after it has been shared. All database schema changes should be made through new Flyway migrations.

---

## Project Status

**Current Stage: Initial Development**

- [x] Project configuration
- [x] Database schema design
- [x] Flyway migrations
- [x] Global error handling
- [x] User registration
- [x] User authentication and authorization
- [x] JWT access token implementation
- [x] Refresh token rotation and family management
- [x] Google sign-in (OAuth2)
- [x] Current user endpoint (`GET /api/v1/users/me`)
- [x] User profile management
- [x] Cloudinary integration
- [ ] Profile picture upload
- [x] Template management
- [x] Dynamic field management
- [x] Application creation from templates
- [x] Independent application schema snapshots
- [x] Individual application field customization
- [x] Dynamic form generation
- [x] Application data validation
- [x] Application file uploads
- [x] Dashboard statistics
- [x] Frontend integration of authentication, templates, applications, dashboard and files
- [ ] API documentation
- [ ] Unit and integration testing

---

## Documentation

| File | Covers |
|---|---|
| `SECURITY.md` | Filter chains, tokens, Google sign-in, configuration |
| `auth.md` | Auth module endpoints and flows |
| `user.md` | User module and `UserService` |
| `template.md` | Template module endpoints, rules and limits |
| `application.md` | Application module endpoints, rules, validation and limits |
| `file.md` | File module, Cloudinary storage, links and cleanup |
| `dashboard.md` | Dashboard statistics |
| `exception/README.md` | Error handling conventions |

---

## Future Improvements

Potential future enhancements include:

- User profile management and profile pictures.
- Rate limiting on login and registration.
- Email verification.
- Server-side search, filtering, sorting and paging of applications.
- Application deadlines and reminders.
- Export application records.
- Resume version management.
- Interview tracking.
- Integration with external job platforms.
- Application activity history.
- Automated tests.

---

## License

License information will be added later.

---

**ApplyDB — One place to organize every job application.**