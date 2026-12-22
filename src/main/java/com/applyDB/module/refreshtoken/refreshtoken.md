# Refresh token module

Issues, rotates and revokes refresh tokens. It has no endpoints. `auth` calls it.

Package: `com.applyDB.module.refreshtoken`

## Classes

| Class | Job |
|---|---|
| `service/RefreshTokenService` | Issue, rotate, revoke |
| `repository/RefreshTokenRepository` | Lookup by hash with a row lock, revoke a family |
| `entity/RefreshToken` | Maps `refresh_tokens` |
| `dto/RotatedToken` | `userId` and the new raw token |
| `exception/InvalidRefreshTokenException` | 401 |

## Service methods other modules may call

| Method | Use |
|---|---|
| `issue(userId)` | Starts a new family and returns the raw token |
| `rotate(rawToken)` | Revokes the old token and returns a new one in the same family |
| `revoke(rawToken)` | Revokes the token's family. Unknown tokens are ignored |

## Rules

- A token is 32 random bytes, Base64URL encoded. Only its SHA-256 hash is stored.
- The lifetime is `app.security.refresh-token-ttl`. Each rotation starts a new lifetime.
- Using an already revoked token revokes the whole family. This is committed even though the call throws.
- An unknown or expired token is rejected without revoking anything.
- `rotate` locks the row, so one token cannot be rotated twice at once.

## Not built yet

- Revoking all of a user's sessions
- Deleting expired tokens
- Automated tests