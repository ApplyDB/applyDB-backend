# Security

Stateless JWT authentication with Spring Security 7. Every endpoint is protected unless listed as public.

## What lives where

| Class | Location (`com.applyDB.…`) | Job |
|---|---|---|
| `SecurityConfig` | `config.security` | Filter chain, access rules, CORS, password encoder |
| `SecurityProperties` | `config.security` | `app.security.*` settings |
| `JwtService` | `infrastructure.security` | Creates and verifies access tokens |
| `JwtAuthenticationFilter` | `infrastructure.security` | Reads the Bearer token |
| `AuthPrincipal` | `infrastructure.security` | The logged-in user's ID |
| `SecurityErrorHandler` | `infrastructure.security` | 401 and 403 responses |
| `CustomUserDetails`, `CustomUserDetailsService` | `module.user.service` | Loads a user by email for password login |

## Public endpoints

- `POST /api/v1/auth/register`, `/login`, `/refresh`, `/logout` (rules are ready, endpoints not built yet)
- `/actuator/health`, `/error`
- `/v3/api-docs/**`, `/swagger-ui/**`, `/swagger-ui.html` (disable springdoc in production)

## Using the logged-in user

Never accept a user ID from the request. Take it from the principal:

```java
@GetMapping
public List<TemplateResponse> list(@AuthenticationPrincipal AuthPrincipal principal) {
    return templateService.findAll(principal.id());
}
```

The client sends `Authorization: Bearer <access-token>`.

## Making an endpoint public

Add it to `authorizeHttpRequests` in `SecurityConfig`, above `anyRequest().authenticated()`. Name the HTTP method and exact path where possible.

## Configuration

```yaml
app:
  security:
    jwt-secret: ${JWT_SECRET}
    access-token-ttl: 15m
    frontend-url: ${FRONTEND_URL:http://localhost:5173}
```

Generate a secret with `openssl rand -base64 32`. Never commit it.

## Design choices

- **Access token:** HS256, 15 minutes, holds only the user ID and standard claims.
- **No database lookup per request:** a disabled user keeps access until the token expires.
- **Passwords:** `DelegatingPasswordEncoder` (BCrypt by default). Never store or log plain text.
- **CSRF:** disabled, because the API authenticates with the Bearer header. Any endpoint that relies on a cookie needs its own protection.
- **CORS:** only `frontend-url` is allowed, with credentials.

## Not built yet

- Registration and login.
- Refresh tokens: SHA-256 hashed, rotated, grouped by family, sent in an `HttpOnly`, `SameSite=Lax` cookie. This assumes the frontend and API are on the same site.
- Google sign-in (OAuth2). Needs a `V2` migration, since `users.password` is currently `NOT NULL`.