# File module

Stores files that users attach to applications. Bytes live in Cloudinary as private files. The database keeps one row per file, and every file link is signed and expires.

Package: `com.applyDB.module.file`. The Cloudinary code is in `com.applyDB.infrastructure.storage`.

## Endpoint

Needs `Authorization: Bearer <access-token>`. The user ID comes from `AuthPrincipal`.

| Method | Path | Purpose | Success |
|---|---|---|---|
| POST | `/api/v1/files` | Upload one file (`multipart/form-data`, field `file`) | 201 |

There is no endpoint to read, list or delete a file. Files are reached only through the applications that use them.

### Response body

```json
{
  "id": "0192f0c8-...",
  "name": "resume.pdf",
  "size": 48213,
  "mimeType": "application/pdf",
  "url": "https://api.cloudinary.com/v1_1/<cloud>/raw/download?..."
}
```

This is the frontend's `ApplicationFile` shape. `mimeType` is the type the server derived from the extension, never the one the client declared. `url` is a signed link that stops working after `app.files.url-ttl` (30 minutes).

### Errors

| Status | When |
|---|---|
| 400 | No file, empty file, unknown name or extension, type not allowed, content does not match the type |
| 401 | Missing or invalid access token |
| 413 | The file is over the size limit |
| 429 | Upload limit reached (30 per hour per user) |
| 502 | Cloudinary could not be reached or refused the request |

## How a file is used

1. The browser uploads the file with `POST /api/v1/files` and gets an `id`.
2. The form saves the application with `{ "id": "<file id>" }` as the FILE value (see `application.md`).
3. The application module asks this module to attach the file.

Until step 3 the file is `PENDING`. Because the application ID is not known when a file is picked, uploading and attaching are two separate steps.

## Classes

| Class | Package | Job |
|---|---|---|
| `FileController` | `module.file.controller` | `POST /files` |
| `FileService` | `module.file.service` | Validation, upload, attaching, links, cleanup |
| `FileCleanupJob` | `module.file.service` | Scheduled trigger for `FileService.cleanup()` |
| `StoredFileRepository` | `module.file.repository` | Scoped queries, row locking, cleanup query |
| `StoredFile`, `FileStatus` | `module.file.entity` | Maps `stored_files`; changes only through its methods |
| `FileResponse`, `FileInfo` | `module.file.dto` | The upload response and the short record that applications keep |
| `InvalidFileException` | `module.file.exception` | 400 |
| `FileTooLargeException` | `module.file.exception` | 413 |
| `FileStorage` | `infrastructure.storage` | Interface: upload, signed link, delete |
| `CloudinaryFileStorage` | `infrastructure.storage.cloudinary` | The only class that talks to Cloudinary |
| `CloudinaryProperties`, `CloudinaryConfig` | `infrastructure.storage.cloudinary` | Settings and the `Cloudinary` bean |
| `FileProperties`, `StorageConfig` | `infrastructure.storage` | Limits, link lifetime, cleanup timing, scheduling switched on |
| `StorageException` | `infrastructure.storage` | 502 |

## Service methods other modules may call

| Method | Use |
|---|---|
| `findUsable(userId, fileId, applicationId)` | The file as a `FileInfo`, if the user owns it and it is unattached or already attached to this application. `applicationId` is null while an application is being created |
| `syncAttachments(userId, applicationId, referenced)` | Makes the application own exactly these files. New ones become attached, and files it owned before that are no longer in the set are marked for deletion. Throws 400 if a file is not available |
| `releaseAll(applicationId)` | The application is being deleted: all its files are marked for deletion |
| `getResponses(userId, ids)` | Files with fresh signed links, by ID. Files that are gone or being deleted are left out |

## Data model

Table `stored_files` (see `V4__stored_files.sql`).

| Column | Notes |
|---|---|
| `id` | Created by the database |
| `user_id` | Owner. Rows are deleted with the user |
| `application_id` | Set when attached. A plain UUID in the entity. In the database a foreign key with `ON DELETE SET NULL` |
| `storage_key` | `<userId>/<uuid>.<ext>`. Unique. Never sent to the client |
| `original_name` | The name the user uploaded, cleaned and up to 255 characters |
| `mime_type`, `size_bytes` | Taken from the extension and the real content length |
| `status` | `PENDING`, `ATTACHED` or `DELETING` |
| `created_at` | Upload time |

Lifecycle:

```text
upload            attach (application saved)        removed or application deleted
  |                      |                                   |
  v                      v                                   v
PENDING  ---------->  ATTACHED  ---------------------->  DELETING  ---->  row and file removed
  |                                                                          ^
  +--- never attached, older than app.files.unattached-ttl ------------------+
```

## Rules

- **Allowed types:** `pdf`, `doc`, `docx`, `txt`, `png`, `jpg`, `jpeg`, `webp`. The extension decides, and the first bytes of the file must look like that type (for example `%PDF-` for a PDF). A text file only has to contain no null bytes.
- **The client's content type is ignored.** The stored type comes from the extension.
- **The key is chosen by the server.** The client never influences where a file is stored.
- **Files are private.** They are uploaded to Cloudinary as `raw` assets with the `authenticated` delivery type, so there is no public URL. Access is only through signed download links made by the backend.
- **Links are never stored.** A fresh link is signed every time an application is returned. Signing happens on the server and does not call Cloudinary.
- **Ownership:** every lookup uses the file ID and the user ID together. Another user's file is reported as "not found".
- **One application at a time:** a file can belong to only one application. Attaching locks the rows, so two requests cannot claim the same file.
- **The upload does not hold a database transaction.** If saving the row fails after the upload, the uploaded file is removed again.
- **Deleting never blocks on storage.** Removing a file from an application or deleting the application only changes the status to `DELETING`. The cleanup job removes the file from Cloudinary.
- **Cleanup** runs `app.files.cleanup-delay` (15 minutes) after the previous run finished, starting one minute after startup. Each run handles up to 50 rows. It removes rows that are `DELETING`, `PENDING` for longer than `app.files.unattached-ttl` (24 hours), or `ATTACHED` without an application. If Cloudinary fails, the row stays and the next run tries again. A file already missing in Cloudinary counts as deleted.

## Configuration

In `application.yml`:

| Property | Value | Meaning |
|---|---|---|
| `spring.servlet.multipart.max-file-size` | `5MB` | Hard limit enforced by Spring |
| `spring.servlet.multipart.max-request-size` | `6MB` | |
| `app.files.max-size` | `5MB` | Limit checked by the service. Keep it equal to the multipart limit, and to `MAX_BYTES` in the frontend `fileService` |
| `app.files.url-ttl` | `30m` | How long a signed link works |
| `app.files.unattached-ttl` | `24h` | How long an unattached upload is kept |
| `app.files.cleanup-delay` | `PT15M` | Pause between cleanup runs. Written in ISO form because `@Scheduled` reads it |
| `app.storage.cloudinary.folder` | `applydb` | Folder prefix in Cloudinary |
| `app.rate-limit.rules.file-upload` | 30 per `1h` | Uploads per user |

In `.env`:

```env
CLOUDINARY_CLOUD_NAME=
CLOUDINARY_API_KEY=
CLOUDINARY_API_SECRET=
```

The secret never leaves the backend, and `CloudinaryProperties.toString()` leaves it out of logs.

## Frontend notes

- Picking a file uploads it at once, through `fileService.upload` (`src/services/api/fileService.ts`), with an "Uploading…" state. The form then holds the returned object, and saving the application sends it.
- Without `VITE_API_URL`, the mock `fileService` keeps files as data URLs, with a 1 MB limit.
- `src/services/api/http.ts` sends a `FormData` body as multipart and everything else as JSON.
- A signed link works for 30 minutes. A page that stays open longer shows links that no longer work until the data is refetched, which happens when you come back to the tab.
- The preview dialog uses the link directly, with an "Open in a new tab" fallback.

## Not built yet

- A way to get a fresh link without reloading an application
- Per-user storage limits
- Virus scanning
- Removing a user's files from Cloudinary when the user is deleted (the rows disappear, the files stay)
- Coordinating cleanup between several running copies of the app
- Automated tests