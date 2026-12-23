# Exception handling

One global handler, per-module exception classes. Every error is returned as a `ProblemDetail` JSON response.

## What lives where

| Location | Contains |
|---|---|
| `com.applyDB.common.exception` | `GlobalExceptionHandler`, `ApiException`, shared exceptions |
| `com.applyDB.module.<name>.exception` | Errors that belong to one module |

Modules may import from `common`. `common` never imports from a module.

## Throwing an error

Throw from the service layer. Do not catch it in the controller. The one exception is request rate limiting, which throws from `RateLimiter`, called by an interceptor.

```java
throw new ResourceNotFoundException("Template not found");
throw new ConflictException("Email is already registered");
```

The message is sent to the client, so never include SQL, stack traces, tokens or other users' data.

## Adding a module exception

Extend `ApiException` (or a shared subclass). The global handler picks it up with no changes.

```java
package com.applyDB.module.auth.exception;

import com.applyDB.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidRefreshTokenException extends ApiException {

    public InvalidRefreshTokenException() {
        super(HttpStatus.UNAUTHORIZED, "Invalid refresh token");
    }
}
```

## Handled automatically

| Cause | Status |
|---|---|
| `ApiException` and subclasses | as defined by the exception |
| `TooManyRequestsException` (rate limits) | 429 |
| Validation failure | 400, with an `errors` list |
| Malformed JSON, wrong parameter type | 400 |
| `AuthenticationException` (login) | 401 |
| `AccessDeniedException` | 403 |
| Data integrity violation, `@Version` conflict | 409 |
| Anything else | 500, details only in the log |

Standard Spring MVC errors (such as 404 for an unknown route or 405) keep their normal status.

## Response examples

```json
{
  "status": 404,
  "title": "Not Found",
  "detail": "Template not found",
  "instance": "/api/v1/templates/123"
}
```

```json
{
  "status": 400,
  "title": "Bad Request",
  "detail": "Validation failed",
  "instance": "/api/v1/auth/register",
  "errors": [
    { "field": "email", "message": "must be a well-formed email address" }
  ]
}
```

```json
{
  "status": 429,
  "title": "Too Many Requests",
  "detail": "Too many requests. Try again in 720 seconds",
  "instance": "/api/v1/auth/register"
}
```

## Good to know

- Errors raised inside security filters (missing or invalid JWT) never reach this handler. `SecurityErrorHandler` in `infrastructure/security` handles them.
- Do not add a `@RestControllerAdvice` to a module unless it needs special response behaviour. If it does, scope it with `basePackages` and give it a higher `@Order` priority than the global handler.