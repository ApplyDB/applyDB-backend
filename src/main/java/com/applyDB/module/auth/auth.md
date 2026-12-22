# Auth module

Registration, password login, Google sign-in, token refresh and logout. For token rules, filter chains and configuration, see `SECURITY.md`.

Package: `com.applyDB.module.auth`

## Endpoints

| Method | Path | Success | Errors |
|---|---|---|---|
| POST | `/api/v1/auth/register` | 201, `{id, name, email}` | 400 validation, 409 email already registered |
| POST | `/api/v1/auth/login` | 200, `{accessToken, tokenType, expiresIn}` + refresh cookie | 400 validation, 401 invalid email or password |
| POST | `/api/v1/auth/refresh` | 200, same as login + new refresh cookie | 401 invalid refresh token |
| POST | `/api/v1/auth/logout` | 204, cookie cleared | none (safe to repeat) |
| GET | `/oauth2/authorization/google` | redirect to Google | |
| GET | `/login/oauth2/code/google` | redirect to the frontend | |
| PUT | `/api/v1/auth/email` | 204 | 400 validation, wrong password or no password, 401, 409 email taken |
| PUT | `/api/v1/auth/password` | 204 + new refresh cookie | 400 validation, wrong, unchanged or no password, 401 |

The refresh token is never in a response body. It travels only in the `refreshToken` cookie.

## Classes

| Class | Job |
|---|---|
| `controller/AuthController` | The four JSON endpoints |
| `controller/RefreshCookie` | Builds and clears the refresh cookie |
| `service/AuthService` | Register, login, refresh, logout |
| `service/OAuthLoginService` | Finds or creates the user for a Google sign-in |
| `oauth/OAuth2LoginSuccessHandler` | Issues the refresh cookie, redirects to the frontend |
| `oauth/OAuth2LoginFailureHandler` | Redirects to the frontend with an error |
| `entity/OAuthAccount`, `repository/OAuthAccountRepository` | Links a provider account to a user |
| `dto/` | `RegisterRequest`, `RegisterResponse`, `LoginRequest`, `AccessTokenResponse`, `AuthTokens`, `OAuthProfile` |
| `exception/OAuthLoginException`, `OAuthError` | Google sign-in failures |

## Registration

1. `RegisterRequest` is validated: name up to 100 characters, a valid email up to 254, a password of 8 characters or more and at most 72 bytes (BCrypt's limit).
2. `AuthService` hashes the password, so the raw password never leaves this module.
3. `UserService.createUser` saves the user. Registration does **not** log the user in.

## Login, refresh, logout

- **Login:** `AuthenticationManager` checks the email and password through `CustomUserDetailsService`. On success, `AuthService` creates an access token and starts a new refresh token family.
- **Refresh:** rotates the refresh token and returns a new access token. A missing cookie, an unknown token, an expired token or a reused token all return the same 401. Reuse also revokes the whole family.
- **Logout:** revokes the token's family and clears the cookie.

`AuthService.refresh` is deliberately **not** `@Transactional`. An outer transaction would roll back the family revocation when the exception is thrown.

## Google sign-in

1. The frontend sends the browser to `/oauth2/authorization/google`.
2. On return, `OAuthLoginService` applies these rules:

| Situation | Result |
|---|---|
| Google account already linked | Log in (fails if the user is disabled) |
| Google email not verified | `email_not_verified` |
| Email already registered | `account_exists`, never linked automatically |
| New email | Create a user with no password and link the Google account |

3. The success handler sets the refresh cookie and redirects to `{frontendUrl}/oauth/success`. Errors redirect to `{frontendUrl}/login?error=<code>`.
4. The frontend then calls `POST /api/v1/auth/refresh` to get an access token.

## Talking to other modules

`auth` uses only services of other modules:

- `UserService`: `createUser`, `existsByEmail`, `isEnabled`, `findPasswordHash`, `changeEmail`, `changePassword`
- `RefreshTokenService` (module `refreshtoken`): `issue`, `rotate`, `revoke`, `revokeAll`
- `JwtService` (`infrastructure.security`): `createAccessToken`

Nothing outside `auth` should use `OAuthAccountRepository`.

## Testing by hand

```bash
curl -i -X POST localhost:8080/api/v1/auth/register -H "Content-Type: application/json" \
  -d '{"name":"Test User","email":"test@example.com","password":"password123"}'

curl -i -c cookies.txt -X POST localhost:8080/api/v1/auth/login -H "Content-Type: application/json" \
  -d '{"email":"test@example.com","password":"password123"}'

curl -i -b cookies.txt -c cookies.txt -X POST localhost:8080/api/v1/auth/refresh
curl -i -b cookies.txt -X POST localhost:8080/api/v1/auth/logout
```

Run with `COOKIE_SECURE=false` for local HTTP. For Google, open `http://localhost:8080/oauth2/authorization/google` in a browser.