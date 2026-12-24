# Refresh token module

Issues, rotates, revokes and cleans up refresh tokens. No endpoints; `auth` calls it.

Package: `com.applyDB.module.refreshtoken`

## Classes

| Class | Job |
|---|---|
| `service/RefreshTokenService` | Issue, rotate, revoke |
| `service/RefreshTokenCleanupJob` | Deletes expired tokens on a schedule |
| `repository/RefreshTokenRepository` | Locked lookup by hash, revoke a family or a user, batched delete of expired rows |
| `entity/RefreshToken` | Maps `refresh_tokens` |
| `dto/RotatedToken` | `userId` and the new raw token |
| `exception/InvalidRefreshTokenException` | 401 |

## Service methods other modules may call

| Method | Use |
|---|---|
| `issue(userId)` | New family, returns the raw token |
| `rotate(rawToken)` | Revokes the old token, returns a new one in the same family |
| `revoke(rawToken)` | Revokes the family. Unknown tokens are ignored |
| `revokeAll(userId)` | Revokes all the user's tokens |

## Rules

- A token is 32 random bytes, Base64URL. Only its SHA-256 hash is stored.
- The lifetime is `app.security.refresh-token-ttl`, renewed on each rotation.
- Using a revoked token revokes its family, committed even though the call throws.
- `rotate` locks the row.

## Cleanup

- Runs every `app.refresh-tokens.cleanup-delay` (default `PT1H`).
- Deletes tokens past `expires_at`, revoked or not, in batches of 1,000. Locked rows are skipped.
- Unexpired revoked tokens are kept for reuse detection.
- Replaying a deleted token returns 401 but does not revoke its family.
- Uses the `expires_at` index from `V5__refresh_tokens_expires_index.sql`.

## Not built yet

- Automated tests