# Auth module

Registration, password login, Google sign-in, refresh, logout, and email and password changes. See `SECURITY.md` for tokens, rate limits and configuration.

Package: `com.applyDB.module.auth`

## Endpoints

| Method | Path | Success | Errors |
|---|---|---|---|
| POST | `/api/v1/auth/register` | 201, `{id, name, email}` | 400, 409, 429 |
| POST | `/api/v1/auth/login` | 200, `{accessToken, tokenType, expiresIn}` + refresh cookie | 400, 401, 429 |
| POST | `/api/v1/auth/refresh` | 200, same as login | 401, 429 |
| POST | `/api/v1/auth/logout` | 204, cookie cleared | none |
| PUT | `/api/v1/auth/email` | 204 | 400, 401, 409, 429 |
| PUT | `/api/v1/auth/password` | 204 + new refresh cookie | 400, 401, 429 |
| GET | `/oauth2/authorization/google` | redirect to Google | |
| GET | `/login/oauth2/code/google` | redirect to the frontend | |

`/email` takes `{email, currentPassword}` and `/password` takes `{currentPassword, newPassword}`. Both need an access token.

## Classes

| Class | Job |
|---|---|
| `controller/AuthController` | The JSON endpoints |
| `controller/RefreshCookie` | Builds and clears the refresh cookie |
| `service/AuthService` | Register, login, refresh, logout, account changes |
| `service/OAuthLoginService` | Google sign-in rules |
| `oauth/OAuth2LoginSuccessHandler`, `OAuth2LoginFailureHandler` | Finish the Google flow |
| `entity/OAuthAccount`, `repository/OAuthAccountRepository` | Links a provider account to a user |
| `dto/` | `RegisterRequest`, `RegisterResponse`, `LoginRequest`, `AccessTokenResponse`, `AuthTokens`, `OAuthProfile`, `ChangeEmailRequest`, `ChangePasswordRequest` |
| `exception/OAuthLoginException`, `OAuthError` | Google sign-in failures |
| `exception/PasswordCheckException` | 400 |

## Rules

- **Registration:** name up to 100 characters, email up to 254, password of at least 8 characters and at most 72 bytes. It does not log the user in.
- **Login:** starts a new refresh token family.
- **Refresh:** rotates the token. A missing, unknown, expired or reused token returns 401. Reuse revokes the family.
- `refresh` is not `@Transactional`, so the revocation is not rolled back.
- **Logout:** revokes the family.
- **Email and password changes:** need the current password. Google users cannot use them.
- A wrong current password returns 400, not 401, because the frontend treats 401 as an expired session.
- **Password change:** the new one must differ. All refresh tokens are revoked and a new one is issued for this browser.
- **Failed attempts:** 5 failed logins per email and IP, or 5 wrong current passwords per user, in 15 minutes. Successful attempts do not count towards these. The controller passes the client IP to `login`.

## Google sign-in

| Situation | Result |
|---|---|
| Account already linked | Log in, unless disabled |
| Google email not verified | `email_not_verified` |
| Email already registered | `account_exists`, never linked automatically |
| New email | User with no password, linked to Google |

Success redirects to `{frontendUrl}/oauth/success`, and the frontend calls `/refresh`. Errors redirect to `{frontendUrl}/login?error=<code>`.

## Talking to other modules

- `UserService`: `createUser`, `existsByEmail`, `isEnabled`, `findPasswordHash`, `changeEmail`, `changePassword`
- `RefreshTokenService`: `issue`, `rotate`, `revoke`, `revokeAll`
- `JwtService`: `createAccessToken`
- `RateLimiter`: `consume`, `refund`