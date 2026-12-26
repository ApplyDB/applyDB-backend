# ApplyDB

**ApplyDB** is a customizable job application management system that helps users organize, track, and manage their job applications in one place.

Users create reusable templates with custom fields, use them to create job application records, and customize each record without affecting the template or other records.

ApplyDB aims to be a flexible alternative to spreadsheets and traditional job application trackers.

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

- Registration and login.
- Google sign-in (OAuth2).
- Secure password hashing.
- Change name, email and password.
- Upload, replace and remove a profile picture.
- JWT authentication with refresh token rotation and revocation.
- Rate limiting on authentication and uploads.

### 2. Template Management

- Create multiple templates, each with a name and description.
- Add, rename, delete and reorder custom fields.
- Hide and restore fields.
- Configure field types, required fields and type settings.
- Set a default template.
- Reuse templates for many applications.

### 3. Job Application Management

- Create applications from a template.
- View, edit and delete applications.
- Search by index, company, position or template name.
- Filter by company, status, a specific applied date or a date range.
- Sort and page through applications.
- Add, remove, rename and reorder fields in a single application.
- Attach files such as resumes to file fields.

### 4. Independent Application Structure

When an application is created, ApplyDB saves a copy of the template's field definitions. Later template changes do not affect existing applications, and each application can be customized on its own.

### 5. Dynamic Form Generation

- Forms are generated from template definitions, or from the application's saved fields when editing.
- Submitted values are validated against those definitions.

### 6. Flexible Data Storage

- Template structures, application field snapshots and values are stored as PostgreSQL JSONB.
- Users can add or remove custom fields without schema changes.
- Attached files are stored privately in Cloudinary.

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
| JJWT | JSON Web Tokens |
| Bucket4j, Caffeine | Rate limiting |
| SpringDoc OpenAPI | API documentation |
| Spring Boot Actuator | Monitoring |
| Cloudinary (`cloudinary-http5`) | File and image storage |

The frontend is a separate repository, `applyDB-frontend` (React 19, TypeScript, Vite).

---

## Architecture

ApplyDB is a **modular monolith** organized by feature. Each module owns its business logic and persistence.

```text
com.applyDB
├── common/exception
├── config/security
├── infrastructure
│   ├── ratelimit
│   ├── security
│   └── storage
│       └── cloudinary
└── module
    ├── auth
    ├── user
    ├── refreshtoken
    ├── template
    ├── application
    ├── file
    └── dashboard
```

A module contains only the packages it needs, such as `controller`, `service`, `repository`, `entity`, `dto`, `mapper` and `exception`.

### Principles

- Organize by business feature, not by technical layer.
- Never use another module's repositories or entities.
- Modules talk through services and pass DTOs or plain values.
- Cloudinary is hidden behind `FileStorage` (private files) and `ImageStorage` (public images).
- A module that only combines data (`dashboard`) has no entities or repositories.

---

## Database Design

ApplyDB uses seven tables.

### 1. users

| Column | Description |
|---|---|
| id | Unique identifier |
| name | Full name |
| email | Unique, case-insensitive |
| password | Hash. Null for Google-only users |
| profile_picture | Public Cloudinary image URL, optional |
| profile_picture_public_id | Storage key of the picture |
| is_enabled | Whether the account is enabled |
| created_at | Creation time |
| updated_at | Last update time |

### 2. user_oauth_accounts

| Column | Description |
|---|---|
| id | Unique identifier |
| user_id | Linked user |
| provider | For example `google` |
| provider_user_id | The provider's user ID; unique per provider |
| created_at | Link time |

### 3. templates

| Column | Description |
|---|---|
| id | Unique identifier |
| user_id | Owner |
| name | Template name |
| description | Description |
| structure | JSONB field definitions |
| is_default | Default template flag |
| is_deleted | Soft delete flag |
| version | Optimistic locking |
| created_at | Creation time |
| updated_at | Last update time |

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

### 4. job_applications

| Column | Description |
|---|---|
| id | Unique identifier |
| user_id | Owner |
| template_id | Original template |
| app_index | Per-user number, never reused |
| company | Company name |
| position | Position title |
| applied_date | Application date |
| status | `APPLIED`, `ASSESSMENT`, `INTERVIEW`, `OFFER` or `REJECTED` |
| notes | Optional notes |
| schema_snapshot | JSONB copy of the template name and fields |
| data | JSONB field values |
| version | Optimistic locking |
| created_at | Creation time |
| updated_at | Last update time |

A composite foreign key ensures the template belongs to the same user.

```json
{
  "templateName": "Software Engineer",
  "capturedAt": "2026-12-21T08:38:00.920Z",
  "fields": [
    { "id": "f101", "name": "Company Name", "type": "TEXT", "required": true },
    { "id": "f104", "name": "Resume", "type": "FILE", "required": false }
  ]
}
```

Values are stored separately in `data`, keyed by field ID:

```json
{
  "f101": "Google",
  "f104": {
    "id": "0192f0d4-...",
    "name": "resume.pdf",
    "size": 48213,
    "mimeType": "application/pdf"
  }
}
```

Every snapshot field has an entry, with an empty value (`""`, `false`, `[]` or `null`) when nothing was entered. `capturedAt` is an ISO-8601 string because Hibernate's JSON mapper cannot write `java.time` types.

### 5. refresh_tokens

| Column | Description |
|---|---|
| id | Unique identifier |
| user_id | Owner |
| token_hash | SHA-256 hash of the token |
| family_id | Shared by the tokens of one session |
| expires_at | Expiry time |
| revoked_at | Revocation time |
| replaced_by | Replacement token |
| created_at | Creation time |

### 6. application_counters

| Column | Description |
|---|---|
| user_id | One row per user |
| last_index | Last application index handed out |

The counter is increased atomically and only goes up.

### 7. stored_files

| Column | Description |
|---|---|
| id | Unique identifier |
| user_id | Owner |
| application_id | Null while unattached |
| storage_key | Unique, never sent to the client |
| original_name | Uploaded file name |
| mime_type | Derived from the extension |
| size_bytes | Size |
| status | `PENDING`, `ATTACHED` or `DELETING` |
| created_at | Upload time |

Profile pictures are not in this table.

---

## Core Concepts

### Templates are blueprints

A template is only a starting point. Changing it affects only applications created afterwards.

### Applications are independent

```text
Software Engineer template
          |
     +----+----+
     v         v
  Google     Amazon
  own copy   own copy
```

Renaming, adding, deleting or reordering fields in the Google application changes neither the template nor the Amazon application.

### Field IDs are stable

Values are keyed by field ID. Renaming `Salary` to `Expected Salary` keeps the ID and the value.

---

## Application Workflow

1. Register or sign in.
2. Create a template and define its fields.
3. Create an application from the template. Its fields are copied.
4. Fill in the generated form. Files upload as soon as they are chosen.
5. The backend validates the values, saves them and attaches the files.
6. Edit the application at any time, independently of the template.
7. Find applications with search, filters and sorting.

---

## Supported Field Types

| Type | Description |
|---|---|
| TEXT | Single-line text |
| TEXTAREA | Multi-line text |
| NUMBER | Number |
| DATE | Date |
| BOOLEAN | True or false |
| SELECT | One option |
| MULTI_SELECT | Several options |
| URL | Website |
| FILE | File attachment |

Field settings: `required`, `placeholder`, `maxLength` (text), `min` and `max` (number), and `options` (`{ "id", "label" }`) for selects. Select values are stored as option IDs.

See `template.md` and `application.md`.

---

## Authentication and Token Management

- **Access token:** JWT, 15 minutes, sent in the `Authorization` header.
- **Refresh token:** 7 days, in an `HttpOnly`, `SameSite=Lax` cookie. Only its hash is stored.
- **Rotation:** every refresh revokes the old token and issues a new one in the same family.
- **Reuse detection:** using a revoked token revokes its family.
- **Logout:** revokes the family.
- **Password change:** revokes all the user's refresh tokens and issues a new one for the current browser. Other access tokens work until they expire.
- **Email and password changes:** require the current password.
- **Rate limiting:** limits requests and failed password attempts. Exceeding one returns 429.

### Google sign-in

- Identity is Google's user ID, not the email.
- A first-time user gets an account with no password, and cannot change email or password here.
- It is never linked automatically to an existing account with the same email.

See `SECURITY.md`.

---

## File and Image Storage

ApplyDB uses **Cloudinary**.

| | Application files | Profile pictures |
|---|---|---|
| Visibility | Private | Public |
| Access | Signed links, 30 minutes | Permanent URL |
| Types | PDF, DOC, DOCX, TXT, PNG, JPG, JPEG, WEBP | PNG, JPG, JPEG, WEBP |
| Maximum size | 5 MB | 5 MB |
| Recorded in | `stored_files` | `users` |

### Application files

1. The browser uploads with `POST /api/v1/files`. The backend checks type, content and size.
2. The application is saved with the file ID, and the file is attached to it.
3. Replaced or removed files are marked for deletion.
4. A scheduled job removes them, and uploads never attached, from Cloudinary.

The application JSONB keeps only `{ id, name, size, mimeType }`. See `file.md`.

### Profile pictures

Uploaded with `PUT /api/v1/users/me/picture`, cropped to 512×512 and stored under a random ID. The old picture is deleted when replaced or removed. See `user.md`.

### Storage rules

- Never store file bytes in the database.
- Never expose a storage key or a public URL for application files.
- Validate type, content and size on the backend.
- Keep Cloudinary credentials in environment variables.

---

## Data Management Rules

| Action | Result |
|---|---|
| Edit a template or its fields | Existing applications do not change |
| Delete a template | Existing applications remain |
| Change an application's fields or values | Only that application changes |
| Delete an application field | Its value and file are removed |
| Replace or remove an attached file | The old file is deleted |
| Delete an application | Removed permanently with its files; its index is not reused |
| Update a profile picture | The old picture is deleted |
| Change the password | Other sessions are signed out |
| Log out | The session's token family is revoked |

### Validation

- Values are validated against the relevant schema and field types.
- Required fields need valid values.
- Select values must be configured option IDs.
- File values must be the user's own files, not used by another application.
- Field IDs are unique within a schema.
- Users can access only their own records.
- The user ID always comes from the security principal.

---

## Development Setup

### Prerequisites

- Java 25
- PostgreSQL 18
- Maven and Git
- Cloudinary account
- Google Cloud OAuth client

### Clone

```bash
git clone <repository-url>
cd ApplyDB
```

### Environment variables

Create a database, then set these in `.env`:

```env
DB_URL=jdbc:postgresql://localhost:5432/applydb
DB_USERNAME=
DB_PASSWORD=
JWT_SECRET=              # openssl rand -base64 32
FRONTEND_URL=http://localhost:5173
COOKIE_SECURE=false      # local HTTP only
GOOGLE_CLIENT_ID=
GOOGLE_CLIENT_SECRET=
CLOUDINARY_CLOUD_NAME=
CLOUDINARY_API_KEY=
CLOUDINARY_API_SECRET=
```

Never commit secrets. In Google Cloud Console, add `http://localhost:8080/login/oauth2/code/google` as an authorized redirect URI.

Limits are in `application.yml`: `app.files`, `app.profile-picture.max-size`, `app.rate-limit.rules` and `spring.servlet.multipart`.

### Run

```bash
./mvnw spring-boot:run      # Linux, macOS
mvnw.cmd spring-boot:run    # Windows
```

---

## Database Migration

Flyway migrations are in `src/main/resources/db/migration/`:

```text
V1__init_schema.sql
V2__oauth_accounts.sql
V3__application_columns.sql
V4__stored_files.sql
V5__refresh_tokens_expires_index.sql
```

Never edit a shared migration. Add a new one.

---

## Project Status

**Current stage: initial development**

- [x] Project configuration, schema and migrations
- [x] Global error handling
- [x] Registration, login and JWT authentication
- [x] Refresh token rotation and families
- [x] Cleanup of expired refresh tokens.
- [x] Google sign-in
- [x] User profile management
- [x] Profile picture upload
- [x] Template and field management
- [x] Applications with independent schema snapshots
- [x] Data validation
- [x] Application file uploads
- [x] Dashboard statistics
- [x] Server-side search, filtering, sorting and paging
- [x] Frontend integration
- [x] Rate limiting
- [ ] API documentation
- [ ] Unit and integration testing

---

## Documentation

| File | Covers |
|---|---|
| `SECURITY.md` | Filter chains, tokens, Google sign-in, rate limiting, configuration |
| `auth.md` | Auth module |
| `user.md` | User module and profile pictures |
| `refreshtoken.md` | Refresh token module |
| `template.md` | Template module |
| `application.md` | Application module |
| `file.md` | File module, storage, links and cleanup |
| `dashboard.md` | Dashboard statistics |
| `exception/README.md` | Error handling |

---

## Future Improvements

- Email verification and password reset.
- Deadlines and reminders.
- Export of application records.
- Resume version management.
- Interview tracking.
- Job platform integrations.
- Automated tests.

---

## License
Copyright 2026 Md Sakib Hosen (chatok-jnr)

Licensed under the [Apache License 2.0](LICENSE).

---

**ApplyDB — One place to organize every job application.**
