# Security

Stateless JWT authentication with Spring Security 7, plus Google sign-in. Every endpoint is protected unless listed as public.

## What lives where

| Class | Location (`com.applyDB.…`) | Job |
|---|---|---|
| `SecurityConfig` | `config.security` | Two filter chains, access rules, CORS, password encoder |
| `SecurityProperties` | `config.security` | `app.security.*` settings |
| `JwtService` | `infrastructure.security` | Creates and verifies access tokens |
| `JwtAuthenticationFilter` | `infrastructure.security` | Reads the Bearer token |
| `AuthPrincipal` | `infrastructure.security` | The logged-in user's ID |
| `SecurityErrorHandler` | `infrastructure.security` | 401 and 403 responses from the filter chain |
| `RateLimiter`, `RateLimitInterceptor` | `infrastructure.ratelimit` | Rate limiting |
| `AuthController`, `AuthService` | `module.auth` | Register, login, refresh, logout |
| `RefreshCookie` | `module.auth.controller` | Builds the refresh token cookie |
| `OAuthLoginService` | `module.auth.service` | Google sign-in rules |
| `OAuth2LoginSuccessHandler`, `OAuth2LoginFailureHandler` | `module.auth.oauth` | Finish the Google flow and redirect to the frontend |
| `RefreshTokenService` | `module.refreshtoken.service` | Issues, rotates and revokes refresh tokens |
| `CustomUserDetails`, `CustomUserDetailsService` | `module.user.service` | Loads a user by email for password login |

## Filter chains

1. **OAuth chain** (`/oauth2/**`, `/login/oauth2/**`): uses a short-lived session, only to hold the OAuth `state` during the redirect. The session is destroyed when sign-in finishes.
2. **API chain** (everything else): fully stateless, authenticated by the Bearer token.

## Public endpoints

- `POST /api/v1/auth/register`, `/login`, `/refresh`, `/logout`
- `/oauth2/authorization/google` and `/login/oauth2/code/google`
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

Add it to `authorizeHttpRequests` in the API chain of `SecurityConfig`, above `anyRequest().authenticated()`. Name the HTTP method and exact path where possible.

## Tokens

- **Access token:** JWT, HS256, 15 minutes, returned in the response body. It holds only the user ID.
- **Refresh token:** a random string, 7 days. Only its SHA-256 hash is stored. It is sent in an `HttpOnly`, `SameSite=Lax` cookie scoped to `/api/v1/auth`.
- **Rotation:** every refresh revokes the old token and issues a new one in the same family.
- **Reuse detection:** using an already-rotated token revokes the whole family.
- **Logout:** revokes the family. Repeating it is safe.
- A disabled user keeps access until the access token expires, but cannot refresh.
- **Expired** refresh token are deleted automatically(per hour check)
- **Password change:** revokes all the user's refresh tokens and issues a new one for the current browser.

## Login flows

**Password:** `POST /login` returns an access token and sets the refresh cookie.

**Google:** the frontend sends the browser to `/oauth2/authorization/google`. On success, the refresh cookie is set and the browser is redirected to `{frontendUrl}/oauth/success`. The frontend then calls `POST /refresh` for an access token. On failure the redirect is `{frontendUrl}/login?error=<code>`.

| Error code | Meaning |
|---|---|
| `email_not_verified` | Google did not confirm the email |
| `account_exists` | The email is already registered another way |
| `account_disabled` | The linked account is disabled |
| `oauth_failed` | Anything else (see the server log) |

## Google account rules

- Identity is Google's `sub`, stored in `user_oauth_accounts`, never the email.
- A first-time Google user gets a user with **no password**.
- A Google sign-in is **never linked** to an existing account, because emails are not verified at registration. An attacker could otherwise register a victim's address first and keep the password.
- A user created with Google cannot log in with a password.

## Configuration

```yaml
app:
  security:
    jwt-secret: ${JWT_SECRET}               # openssl rand -base64 32
    access-token-ttl: 15m
    refresh-token-ttl: 7d
    cookie-secure: ${COOKIE_SECURE:true}    # false for local HTTP
    frontend-url: ${FRONTEND_URL:http://localhost:5173}

spring:
  security:
    oauth2:
      client:
        registration:
          google:
            client-id: ${GOOGLE_CLIENT_ID}
            client-secret: ${GOOGLE_CLIENT_SECRET}
            scope: [openid, profile, email]
```

Register `{baseUrl}/login/oauth2/code/google` as an authorized redirect URI in Google Cloud Console. Never commit secrets.

## Rate limiting

Token buckets (Bucket4j) held in memory (Caffeine), in `infrastructure.ratelimit`. Limits are set in `app.rate-limit.rules`. Tokens refill gradually.

| Rule | Applies to | Key | Limit |
|---|---|---|---|
| `login` | `POST /auth/login` | IP | 5 per minute |
| `login-failure` | failed logins | email + IP | 5 per 15 minutes |
| `register` | `POST /auth/register` | IP | 5 per hour |
| `refresh` | `POST /auth/refresh` | IP | 60 per minute |
| `password-check` | wrong current password on email or password change | user | 5 per 15 minutes |
| `file-upload` | `POST /files` | user | 30 per hour |
| `picture-upload` | `PUT /users/me/picture` | user | 10 per hour |

- Request limits are applied by `RateLimitInterceptor`, after the security filters.
- Failure limits are applied in `AuthService`. A token is taken before the check and returned on success.
- Over the limit returns 429 with the wait time in `detail`.
- To limit a new route, add a `RateLimitRule`, its config, and an entry in the interceptor's `ROUTES`.

| Class | Job |
|---|---|
| `RateLimiter` | Holds the buckets; `consume` and `refund` |
| `RateLimitRule` | The rules, and whether each is per user |
| `RateLimitProperties` | `app.rate-limit.*` |
| `ClientIpResolver` | The only place the client IP is read |
| `RateLimitInterceptor`, `RateLimitConfig` | Route limits and registration |

**Limitations:** limits reset on restart and are not shared between instances. Many IPs can still guess one email's password. Behind a proxy, users may share one IP until `ClientIpResolver` is adjusted.

## Design choices

- **CSRF:** disabled. The API uses the Bearer header. The refresh and logout cookie relies on `SameSite=Lax`, which assumes the frontend and API are on the same site. A cross-site frontend would need `SameSite=None` plus CSRF protection.
- **CORS:** only `frontend-url` is allowed, with credentials.
- **Passwords:** `DelegatingPasswordEncoder` (BCrypt by default), at most 72 bytes.
- **Login errors:** wrong email, wrong password and disabled account all return the same message.

## Known gaps

- No email verification.
- A password user cannot add Google later, and a Google user cannot set a password.
- Before deploying behind Netlify and Render, check which headers carry the client IP, and set the Google redirect URI to the Netlify domain.
- After a password change, other access tokens work for up to 15 minutes.
- New emails are not verified.