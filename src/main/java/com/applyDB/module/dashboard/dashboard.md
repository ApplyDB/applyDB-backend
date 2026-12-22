# Dashboard module

Statistics for the dashboard page. The module owns no data: it combines counts from the application and template modules.

Package: `com.applyDB.module.dashboard`

## Endpoint

Needs `Authorization: Bearer <access-token>`. The user ID comes from `AuthPrincipal`.

| Method | Path | Purpose | Success |
|---|---|---|---|
| GET | `/api/v1/dashboard/stats` | Counts for the signed-in user | 200 |

### Response body

```json
{
  "totalApplications": 7,
  "templates": 3,
  "inProgress": 4,
  "offers": 1,
  "byStatus": {
    "Applied": 2,
    "Assessment": 1,
    "Interview": 1,
    "Offer": 1,
    "Rejected": 2
  }
}
```

Same shape as the frontend's `DashboardStats` type.

### Errors

| Status | When |
|---|---|
| 401 | Missing or invalid access token |

A user with no data gets 200 with all zeros.

## Classes

| Class | Package | Job |
|---|---|---|
| `DashboardController` | `controller` | Thin HTTP layer |
| `DashboardService` | `service` | Builds the response from two other services |
| `DashboardStatsResponse` | `dto` | Response body |

## Where the numbers come from

| Number | Source |
|---|---|
| `byStatus`, `totalApplications` | `ApplicationService.countByStatus(userId)`, one grouped query |
| `templates` | `TemplateService.count(userId)` |

`DashboardService` is the only caller of both methods.

## Rules

- All five statuses are always present in `byStatus`, with `0` when there are none. The keys are the labels the frontend uses (`Applied`, not `APPLIED`), in the same order as the status list.
- `totalApplications` is the sum of `byStatus`.
- `inProgress` is Applied + Assessment + Interview. `offers` is the Offer count.
- `templates` counts non-deleted templates. Deleting a template does not change `totalApplications`.
- Everything is scoped to the signed-in user.

## Service methods other modules may call

None.

## Frontend notes

- The dashboard calls the backend for the numbers only. The recent applications list and the templates panel use the normal application and template lists.
- The "Recent activity" section and the notification bell were removed. ApplyDB is a single-user app, so there is nothing to notify about, and an activity feed would need its own table.
- `src/services/api/userService.ts` implements only `getDashboardStats`. Profile editing and password change are not built on the backend, so those two methods reject with "… is not available yet".
- The `Activity` and `Notification` types, `src/mocks/notifications.ts` and the matching fields in the mock database are unused.

## Not built yet

- An activity feed
- Reminders and deadline alerts
- Automated tests