# Application module

Job application records. An application is created from a template. The template's name and fields are copied into the application's own `schema_snapshot`, so later template changes never touch it, and each application can be customized on its own. File values point to files owned by the file module.

Package: `com.applyDB.module.application`

The API uses the same shape as the frontend (`src/types/index.ts`): `ownerId`, a sequential `index`, `schema` with its fields, and `data` keyed by field ID.

## Endpoints

All endpoints need `Authorization: Bearer <access-token>`. The user ID comes from `AuthPrincipal`, never from the request.

| Method | Path | Purpose | Success |
|---|---|---|---|
| POST | `/api/v1/applications` | Create an application from a template | 201 |
| GET | `/api/v1/applications` | Search, filter, sort and page own applications | 200 |
| GET | `/api/v1/applications/{id}` | Get one application | 200 |
| PATCH | `/api/v1/applications/{id}` | Change core fields, values and/or the application's own fields | 200 |
| DELETE | `/api/v1/applications/{id}` | Delete permanently | 204 |

### List parameters (GET)

All are optional, and filters combine with AND.

| Parameter | Rule | Default |
|---|---|---|
| `q` | Case-insensitive "contains" over index code, company, position and template name. Up to 200 characters | none |
| `company` | Case-insensitive "contains" on company. Up to 200 characters | none |
| `status` | One or more labels, comma-separated | all |
| `date` | Exact applied date (`yyyy-MM-dd`). Not allowed with `from` or `to` | none |
| `from`, `to` | Applied date range, both ends included. Either can be used alone | none |
| `sort` | `index`, `company`, `position`, `appliedDate`, `status`, `template` | `appliedDate` |
| `dir` | `asc` or `desc`. Ties go to the highest index first | `desc` |
| `page` | Starts at 1. A page past the end returns the last page | 1 |
| `size` | 1 to 100 | 8 |

Example: `/api/v1/applications?company=goo&status=Applied,Interview&from=2026-12-01&sort=company&dir=asc`

```json
{ "items": [ ... ], "page": 1, "size": 8, "total": 23, "totalPages": 3 }
```

Each item has the response body shown below, including fresh file links. `totalPages` is at least 1.

### Create request (POST)

```json
{
  "templateId": "0192f0c8-...",
  "company": "Google",
  "position": "Backend Engineer",
  "appliedDate": "2026-12-20",
  "status": "Applied",
  "notes": "Referred by Sara",
  "data": {
    "fld_contact": "Sara",
    "fld_salary": 80000,
    "fld_stage": "opt_1",
    "fld_cv": { "id": "0192f0d4-..." }
  }
}
```

`templateId`, `company`, `position` and `appliedDate` are required. `status` defaults to `Applied`, `notes` is optional and `data` defaults to `{}`.

A FILE value is `{ "id": "<file id>" }` (the ID returned by `POST /api/v1/files`) or `null`. Only the ID is used. If the client sends more properties (name, size, a link), they are ignored.

### Update request (PATCH)

Every property is optional. A missing property means "leave unchanged".

```json
{
  "company": "Google Cloud",
  "position": "Senior Backend Engineer",
  "appliedDate": "2026-12-21",
  "status": "Interview",
  "notes": "",
  "data": { "fld_contact": "Omar" },
  "fields": [
    { "id": "fld_contact", "name": "Recruiter", "type": "TEXT", "required": true }
  ]
}
```

| You send | Result |
|---|---|
| A core field | Only that field changes |
| `notes: ""` | Clears the notes |
| `data` | Validated in full against the application's fields, like on create |
| `fields` only | The new field list replaces the snapshot's fields. Existing `data` is reconciled quietly (see below). Required rules are **not** enforced |
| `fields` and `data` | `data` is validated against the new `fields` |
| `{}` | Nothing changes |

### Response body

```json
{
  "id": "0192f0c8-...",
  "ownerId": "0192e1aa-...",
  "index": 1,
  "company": "Google",
  "position": "Backend Engineer",
  "appliedDate": "2026-12-20",
  "status": "Applied",
  "notes": "",
  "schema": {
    "templateId": "0192f0a1-...",
    "templateName": "Software Engineer",
    "capturedAt": "2026-12-21T08:38:00.920Z",
    "fields": [ ... as in the template ... ]
  },
  "data": {
    "fld_contact": "Sara",
    "fld_salary": 80000,
    "fld_stage": "opt_1",
    "fld_cv": {
      "id": "0192f0d4-...",
      "name": "resume.pdf",
      "size": 48213,
      "mimeType": "application/pdf",
      "url": "https://api.cloudinary.com/v1_1/<cloud>/raw/download?..."
    }
  },
  "createdAt": "2026-12-21T08:38:00.930Z",
  "updatedAt": "2026-12-21T08:38:00.930Z"
}
```

`notes` is `""` when empty. `status` uses the labels `Applied`, `Assessment`, `Interview`, `Offer`, `Rejected`. `data` always holds every field ID of the snapshot.

A FILE value is a full file object with a fresh signed `url` (valid for 30 minutes), or `null` when empty. The link is created on every response and never stored.

### Errors

| Status | When |
|---|---|
| 400 | Validation failure, invalid data, invalid fields, blank company or position, unknown status, a file that is missing or unavailable, unknown `sort` or `dir`, invalid date or date range, `page` or `size` out of range |
| 401 | Missing or invalid access token |
| 404 | Application not found, **including another user's application**. Also on create when the template is missing, deleted or not the user's |
| 409 | Concurrent write (`@Version`) |

Application not found returns 404, never 403, so other users' applications are never confirmed to exist. Data errors use the message format `Field '<name>': <problem>`.

## Classes

| Class | Package | Job |
|---|---|---|
| `ApplicationController` | `controller` | Thin HTTP layer |
| `ApplicationService` | `service` | Create, search, get, update, delete, counts. Copies the snapshot, takes the next index, keeps attached files in sync, adds file links to responses |
| `ApplicationDataValidator` | `service` | `validate` checks submitted values against the fields. `reconcile` adjusts stored values to changed fields. `referencedFileIds` lists the files that values point to |
| `ApplicationRepository` | `repository` | Spring Data repository, scoped queries, the native query that hands out the next index, and the grouped count query |
| `ApplicationSearchRepository`, `ApplicationSearchRepositoryImpl` | `repository` | Native count and page queries with only the filters in use |
| `ApplicationSearchCriteria` | `repository` | Validated search input |
| `ApplicationSort` | `repository` | Whitelist of `ORDER BY` expressions |
| `StatusCount` | `repository` | One row of the grouped count query |
| `Application` | `entity` | Maps `job_applications`; changes only through its methods |
| `ApplicationMapper` | `mapper` | MapStruct, entity to `ApplicationResponse` (also joins `template_id` with the snapshot) |
| `InvalidApplicationException` | `exception` | 400 for invalid applications, data and search parameters |
| `ApplicationStatus` | `dto` | Enum. Stored as `APPLIED`, sent as `Applied` |
| `ApplicationSchema` | `dto` | The JSON stored in `schema_snapshot` |
| `CreateApplicationRequest`, `UpdateApplicationRequest` | `dto` | Request bodies |
| `ApplicationSearchRequest` | `dto` | List query parameters |
| `ApplicationResponse`, `ApplicationSchemaResponse`, `ApplicationPageResponse` | `dto` | Response bodies. `ApplicationResponse.withData` returns a copy with other data |

## Service methods other modules may call

| Method | Use |
|---|---|
| `countByStatus(userId)` | Number of applications per status, with 0 for empty ones. Used by the dashboard |

The module itself calls these methods of other modules:

| Method | Used for |
|---|---|
| `TemplateService.getSnapshotSource(userId, templateId)` | The owner's template name and fields. 404 if missing, deleted or not theirs |
| `TemplateService.normalizeAndValidateFields(fields)` | Trims and validates field definitions with the template rules, when an application's own fields are replaced |
| `FileService.findUsable(userId, fileId, applicationId)` | Checks a submitted file |
| `FileService.syncAttachments(userId, applicationId, ids)` | Attaches files and releases removed ones |
| `FileService.releaseAll(applicationId)` | Releases all files when the application is deleted |
| `FileService.getResponses(userId, ids)` | Fresh signed links for the files in a response |

## Data model

Table `job_applications` (see `V1__init_schema.sql` and `V3__application_columns.sql`).

| Column | Notes |
|---|---|
| `app_index` | Per-user sequence number, shown as `index`. Unique with `user_id`, never reused |
| `company`, `position` | Up to 200 characters, not blank |
| `applied_date` | A date (`yyyy-MM-dd`) |
| `status` | `APPLIED`, `ASSESSMENT`, `INTERVIEW`, `OFFER` or `REJECTED` (CHECK constraint) |
| `notes` | Up to 5000 characters. Blank is stored as null |
| `template_id` | The template the application came from. A composite foreign key makes sure the template belongs to the same user |
| `schema_snapshot` | JSONB: `{ "templateName": "...", "capturedAt": "<ISO-8601 string>", "fields": [ ...FieldDefinition ] }` |
| `data` | JSONB object keyed by field ID. A FILE value is stored as `{ "id", "name", "size", "mimeType" }`, with no link and no bytes |
| `version` | Optimistic locking counter |

Table `application_counters` holds one row per user with `last_index`. It is increased with an atomic `INSERT ... ON CONFLICT DO UPDATE ... RETURNING`. The row lock lasts until the transaction ends, so concurrent creates for one user are serialized.

`capturedAt` is stored as an ISO string, not an `Instant`. Hibernate's own JSON mapper cannot write `java.time` types. The mapper turns it back into an instant for the response.

## Rules

- **The snapshot is a copy.** After create, template changes (edit, add or remove a field, rename, delete) never touch the application. The template row is only soft-deleted, so the composite foreign key keeps holding.
- **Every lookup uses `userId`.** Single records use `id` and `userId` together, and search always filters by `userId`.
- **Search is safe by construction.** Input is bound as parameters, `ORDER BY` comes only from `ApplicationSort`, and `%` and `_` are matched literally.
- **The index code format** (`APP-007`) is defined in the search repository and must match `appCode()` in the frontend.
- **The index is handed out after validation.** A rejected create rolls back, so no index is used up. A deleted application's index is never reused.
- **`PATCH` fields:** the new list is trimmed and validated with the template rules (unique IDs and names, options, limits). The snapshot's `templateName` and `capturedAt` never change.
- **`PATCH` with `fields` only:** existing values are reconciled without errors. Values of removed fields are dropped, stale option IDs are cleared, and values of the wrong type are reset. This is the same logic as `reconcileData` in the frontend. A new required field can be saved while it is still empty. A stored file value is kept as long as its field is still a FILE field.
- **Delete is permanent.** There is no `is_deleted` column. The application's files are marked for deletion, and the cleanup job removes them from storage.
- **`@Version`** guards concurrent writes. Clients do not send a version.
- **Text is trimmed:** company, position, notes, and text, URL, date and select values.
- **Files follow the values.** Whenever `data` or `fields` change, the module tells the file module which files the application now uses. New files become attached, and files that are no longer used are released. A file belongs to one application. Status-only or core-field changes do not touch files.
- **File values are never trusted.** Only the file ID is read from the request. The name, size and type come from the file module's own record.

### Validation of `data`

Every field of the snapshot is checked, and missing ones are filled with their empty value.

| Type | Rule | Empty value stored |
|---|---|---|
| TEXT, TEXTAREA | Text. Up to `maxLength`, or 10000 when none is set | `""` |
| URL | Text matching `https?://<host>.<rest>`, up to 2048 characters | `""` |
| DATE | Text in `yyyy-MM-dd` format | `""` |
| NUMBER | A JSON number, within `min` and `max` | `""` |
| BOOLEAN | `true` or `false`. A required BOOLEAN must be `true` | `false` |
| SELECT | An option ID of the field | `""` |
| MULTI_SELECT | A list of option IDs of the field. Duplicates are removed | `[]` |
| FILE | `{ "id": "<file id>" }` of a file the user uploaded that is not attached elsewhere, or already attached to this application | `null` |

Other rules:

- Required fields must not be empty, including required FILE fields.
- A field ID in `data` that is not in the snapshot is rejected.

### Limits

| Rule | Limit |
|---|---|
| Company, position | 200 characters, not blank |
| Notes | 5000 characters |
| Search text (`q`, `company`) | 200 characters |
| Page size | 100 |
| Fields per application | 50 (template rule) |
| Files | See `file.md` |
| Other field limits | As in `template.md` |

## Frontend notes

- The service is `src/services/api/applicationService.ts`. It sends `PATCH` for every kind of change: a status change sends only `status`, the value form sends the core fields and `data`, and the Customize screen sends only `fields`.
- Lists use `useApplicationSearch`: the applications page, the dashboard's recent list (`size=5`) and global search (`size=8`).
- The filters live in the page URL. "In progress" sends `status=Applied,Assessment,Interview`. Status tab counts come from the dashboard stats and ignore the other filters.
- The frontend validates too, but the backend is the authority.
- The `index` in the response is what `appCode(index)` shows.
- A file is uploaded when it is picked (see `file.md`). The form holds the returned file object, and saving sends it as the FILE value.
- The links in a response work for 30 minutes. Reloading or refetching the application gives new ones.

## Not built yet

- A way to refresh file links without refetching the application
- Automated tests