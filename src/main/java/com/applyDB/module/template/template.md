# Template module

Reusable blueprints for job applications. A template is a name, a description and an ordered list of field definitions. Applications copy these definitions into their own `schema_snapshot`, so later template changes never touch existing applications.

Package: `com.applyDB.module.template`

The API uses the same shape as the frontend (`src/types/index.ts`): flat field properties and select options as `{ id, label }`. The editor saves the whole template in one request.

## Endpoints

All endpoints need `Authorization: Bearer <access-token>`. The user ID comes from `AuthPrincipal`, never from the request.

| Method | Path | Purpose | Success |
|---|---|---|---|
| POST | `/api/v1/templates` | Create a template with its fields | 201 |
| GET | `/api/v1/templates` | List own templates, with fields | 200 |
| GET | `/api/v1/templates/{id}` | Get one template | 200 |
| PUT | `/api/v1/templates/{id}` | Replace name, description and all fields at once | 200 |
| PATCH | `/api/v1/templates/{id}` | Change name and/or description only | 200 |
| DELETE | `/api/v1/templates/{id}` | Soft delete | 204 |
| PUT | `/api/v1/templates/{id}/default` | Make this the default template | 200 |

The list is ordered default first, then newest first. The current frontend does not call `PATCH` or `/default`.

### Request body (POST and PUT)

```json
{
  "name": "Software Engineer",
  "description": "Backend roles",
  "fields": [
    {
      "id": "fld_a1",
      "name": "Stage",
      "type": "SELECT",
      "required": false,
      "options": [
        { "id": "opt_1", "label": "Applied" },
        { "id": "opt_2", "label": "Interview" }
      ]
    },
    { "id": "fld_b2", "name": "Salary", "type": "NUMBER", "required": false, "min": 0 }
  ]
}
```

`name` and `fields` are required. `description` is optional. Field order is the order of the array.

### Response body

```json
{
  "id": "0192f0c8-...",
  "ownerId": "0192e1aa-...",
  "name": "Software Engineer",
  "description": "Backend roles",
  "fields": [ ... as sent ... ],
  "defaultTemplate": false,
  "version": 0,
  "createdAt": "2026-12-20T09:30:00Z",
  "updatedAt": "2026-12-20T09:30:00Z"
}
```

`description` is `""` when empty. Field properties with no value are left out, never `null`. `defaultTemplate` and `version` are extras the frontend ignores.

### Errors

| Status | When |
|---|---|
| 400 | Validation failure, invalid fields, blank name on `PATCH` |
| 401 | Missing or invalid access token |
| 404 | Template not found, **including another user's template and deleted templates** |
| 409 | Concurrent write (`@Version`) or default-template race (unique index) |

Template not found returns 404, never 403, so other users' templates are never confirmed to exist. Field errors use the message format `Field '<name>': <problem>`.

## Classes

| Class | Package | Job |
|---|---|---|
| `TemplateController` | `controller` | Thin HTTP layer |
| `TemplateService` | `service` | All template operations, trims text, builds the structure. Also the methods other modules call |
| `TemplateStructureValidator` | `service` | Checks the whole structure on every save |
| `TemplateRepository` | `repository` | Spring Data repository, scoped queries |
| `Template` | `entity` | Maps `templates`; changes only through its methods |
| `TemplateMapper` | `mapper` | MapStruct, entity to `TemplateResponse` |
| `InvalidTemplateException` | `exception` | 400 for invalid templates and fields |
| `FieldType`, `SelectOption`, `FieldDefinition`, `TemplateStructure` | `dto` | The JSON stored in `structure` and used in requests and responses |
| `SaveTemplateRequest`, `UpdateTemplateRequest` | `dto` | Request bodies |
| `TemplateResponse` | `dto` | Response body |
| `TemplateSnapshotSource` | `dto` | A template's ID, name and fields, for other modules |

## Service methods other modules may call

| Method | Use |
|---|---|
| `getSnapshotSource(userId, id)` | Returns a `TemplateSnapshotSource` (ID, name, fields) for copying into an application snapshot. 404 if the template is missing, deleted or not the user's |
| `normalizeAndValidateFields(fields)` | Trims and validates a list of field definitions with the template rules, and returns the normalized list. Throws `InvalidTemplateException` (400) when invalid. The application module uses it when a user customizes an application's fields |
| `count(userId)` | Number of the user's templates. Deleted templates are not counted. Used by the dashboard |

## Data model

Table `templates` (see `V1__init_schema.sql`). `structure` is JSONB: `{ "fields": [ ...FieldDefinition ] }`.

| Property | Applies to | Notes |
|---|---|---|
| `id` | all | Created by the client, validated by the server |
| `name`, `type`, `required` | all | `required` defaults to false |
| `placeholder` | all | Blank becomes absent |
| `maxLength` | TEXT, TEXTAREA | 1 to 10000 |
| `min`, `max` | NUMBER | `min` must not be greater than `max` |
| `options` | SELECT, MULTI_SELECT | `[{ id, label }]`, required on these types, not allowed elsewhere |

Field types: `TEXT`, `TEXTAREA`, `NUMBER`, `DATE`, `BOOLEAN`, `SELECT`, `MULTI_SELECT`, `URL`, `FILE`.

Application data stores option IDs, not labels, so renaming an option never breaks saved values.

## Rules

- Field IDs and option IDs are created by the client. The server only checks them: they must match `[A-Za-z0-9_-]`, up to 32 characters, and be unique (field IDs within the template, option IDs within the field).
- Field names are unique within a template, ignoring case. Option labels are unique within a field, ignoring case.
- Text is trimmed: template name, description, field names, placeholders, option labels. Blank placeholders and blank descriptions are stored as null.
- `PUT` is all-or-nothing and replaces everything. Fields missing from the body are removed.
- `PATCH` changes only the properties that are sent. A blank description clears it. A blank name is rejected.
- Only one non-deleted template per user can be the default (partial unique index). Setting a new default clears the old one first. Deleting the default template clears the flag; nothing is promoted automatically.
- Delete is soft: `is_deleted = true`. The entity has `@SQLRestriction("is_deleted = false")`, so deleted templates are invisible to every query. Existing applications keep working because the row remains.
- Every lookup uses `id` and `userId` together.
- `@Version` guards concurrent writes. Clients do not send a version.
- `FieldDefinition` uses `@JsonInclude(NON_NULL)` from `com.fasterxml.jackson.annotation`. It is the only place Jackson annotations are used.
- `FieldDefinition.required` is a `Boolean` that defaults to false. A primitive `boolean` makes Jackson 3 reject a missing value.

### Validation limits

| Rule | Limit |
|---|---|
| Fields per template | 50 |
| Template name | 100 characters, not blank |
| Description | 2000 characters |
| Field name | 100 characters, not blank |
| Placeholder | 255 characters |
| Options per select field | 1 to 50, each label up to 100 characters, not blank |
| `maxLength` | 1 to 10000, text types only |

## Frontend notes

- Duplicate is done in the frontend: it reads a template and creates a copy with new field IDs and "(copy)" in the name. There is no backend endpoint.
- Hiding and restoring fields is not supported (the editor has no such feature).
- Per-field endpoints (add, update, delete, reorder) existed briefly and were removed. The editor saves the whole template.

## Not built yet

- Unique template names (would need a new Flyway migration)
- Automatic default for a user's first template, and a starter template at registration
- Restoring a deleted template
- Automated tests