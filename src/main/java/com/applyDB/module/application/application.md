# Application module

Job application records. An application is created from a template. The template's name and fields are copied into the application's own `schema_snapshot`, so later template changes never touch it, and each application can be customized on its own.

Package: `com.applyDB.module.application`

The API uses the same shape as the frontend (`src/types/index.ts`): `ownerId`, a sequential `index`, `schema` with its fields, and `data` keyed by field ID.

## Endpoints

All endpoints need `Authorization: Bearer <access-token>`. The user ID comes from `AuthPrincipal`, never from the request.

| Method | Path | Purpose | Success |
|---|---|---|---|
| POST | `/api/v1/applications` | Create an application from a template | 201 |
| GET | `/api/v1/applications` | List own applications, highest index first | 200 |
| GET | `/api/v1/applications/{id}` | Get one application | 200 |
| PATCH | `/api/v1/applications/{id}` | Change core fields, values and/or the application's own fields | 200 |
| DELETE | `/api/v1/applications/{id}` | Delete permanently | 204 |

The list returns every application with its snapshot and data. Searching, filtering, sorting and paging are done by the frontend.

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
    "fld_cv": null
  }
}
```

`templateId`, `company`, `position` and `appliedDate` are required. `status` defaults to `Applied`, `notes` is optional and `data` defaults to `{}`.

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
    "fld_cv": null
  },
  "createdAt": "2026-12-21T08:38:00.930Z",
  "updatedAt": "2026-12-21T08:38:00.930Z"
}
```

`notes` is `""` when empty. `status` uses the labels `Applied`, `Assessment`, `Interview`, `Offer`, `Rejected`. `data` always holds every field ID of the snapshot.

### Errors

| Status | When |
|---|---|
| 400 | Validation failure, invalid data, invalid fields, blank company or position, unknown status |
| 401 | Missing or invalid access token |
| 404 | Application not found, **including another user's application**. Also on create when the template is missing, deleted or not the user's |
| 409 | Concurrent write (`@Version`) |

Application not found returns 404, never 403, so other users' applications are never confirmed to exist. Data errors use the message format `Field '<name>': <problem>`.

## Classes

| Class | Package | Job |
|---|---|---|
| `ApplicationController` | `controller` | Thin HTTP layer |
| `ApplicationService` | `service` | Create, list, get, update and delete. Copies the snapshot, takes the next index |
| `ApplicationDataValidator` | `service` | `validate` checks submitted values against the fields. `reconcile` adjusts stored values to changed fields |
| `ApplicationRepository` | `repository` | Spring Data repository, scoped queries, and the native query that hands out the next index |
| `Application` | `entity` | Maps `job_applications`; changes only through its methods |
| `ApplicationMapper` | `mapper` | MapStruct, entity to `ApplicationResponse` (also joins `template_id` with the snapshot) |
| `InvalidApplicationException` | `exception` | 400 for invalid applications and data |
| `ApplicationStatus` | `dto` | Enum. Stored as `APPLIED`, sent as `Applied` |
| `ApplicationSchema` | `dto` | The JSON stored in `schema_snapshot` |
| `CreateApplicationRequest`, `UpdateApplicationRequest` | `dto` | Request bodies |
| `ApplicationResponse`, `ApplicationSchemaResponse` | `dto` | Response bodies |

## Service methods other modules may call

None yet. The dashboard will need counts by status, and it will be added when that feature is planned.

The module itself calls two `TemplateService` methods:

| Method | Used for |
|---|---|
| `getSnapshotSource(userId, templateId)` | Returns the owner's template name and fields. 404 if missing, deleted or not theirs |
| `normalizeAndValidateFields(fields)` | Trims and validates field definitions with the template rules, when an application's own fields are replaced |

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
| `data` | JSONB object keyed by field ID |
| `version` | Optimistic locking counter |

Table `application_counters` holds one row per user with `last_index`. It is increased with an atomic `INSERT ... ON CONFLICT DO UPDATE ... RETURNING`. The row lock lasts until the transaction ends, so concurrent creates for one user are serialized.

`capturedAt` is stored as an ISO string, not an `Instant`. Hibernate's own JSON mapper cannot write `java.time` types. The mapper turns it back into an instant for the response.

## Rules

- **The snapshot is a copy.** After create, template changes (edit, add or remove a field, rename, delete) never touch the application. The template row is only soft-deleted, so the composite foreign key keeps holding.
- **Every lookup uses `id` and `userId` together.**
- **The index is handed out after validation.** A rejected create rolls back, so no index is used up. A deleted application's index is never reused.
- **`PATCH` fields:** the new list is trimmed and validated with the template rules (unique IDs and names, options, limits). The snapshot's `templateName` and `capturedAt` never change.
- **`PATCH` with `fields` only:** existing values are reconciled without errors. Values of removed fields are dropped, stale option IDs are cleared, and values of the wrong type are reset. This is the same logic as `reconcileData` in the frontend. A new required field can be saved while it is still empty.
- **Delete is permanent.** There is no `is_deleted` column.
- **`@Version`** guards concurrent writes. Clients do not send a version.
- **Text is trimmed:** company, position, notes, and text, URL, date and select values.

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
| FILE | Only `null` for now | `null` |

Other rules:

- Required fields must not be empty.
- A field ID in `data` that is not in the snapshot is rejected.
- A required FILE field is not enforced yet, because it could never be satisfied. It will be when uploads exist.

### Limits

| Rule | Limit |
|---|---|
| Company, position | 200 characters, not blank |
| Notes | 5000 characters |
| Fields per application | 50 (template rule) |
| Other field limits | As in `template.md` |

## Frontend notes

- The frontend sends `PATCH` for every kind of change: a status change sends only `status`, the value form sends the core fields and `data`, and the Customize screen sends only `fields`.
- The frontend validates too, but the backend is the authority.
- The `index` in the response is what `appCode(index)` shows.
- Dashboard numbers, activity and notifications still come from the frontend mock, so they will not match backend data until those features are built.
- The frontend service `src/services/api/applicationService.ts` is not written yet.

## Not built yet

- File uploads for FILE fields (needs the Cloudinary step)
- Server-side search, filtering, sorting and paging
- Dashboard statistics, activity history and notifications
- A delete that also removes uploaded files
- Automated tests