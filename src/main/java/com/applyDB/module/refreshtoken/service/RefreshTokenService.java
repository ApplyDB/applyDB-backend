package com.applyDB.module.refreshtoken.service;

import com.applyDB.config.security.SecurityProperties;
import com.applyDB.module.refreshtoken.dto.RotatedToken;
import com.applyDB.module.refreshtoken.entity.RefreshToken;
import com.applyDB.module.refreshtoken.exception.InvalidRefreshTokenException;
import com.applyDB.module.refreshtoken.repository.RefreshTokenRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repository;
    private final SecurityProperties properties;

    /** Starts a new token family (a new login). */
    @Transactional
    public String issue(UUID userId) {
        String rawToken = generate();
        save(userId, rawToken, UUID.randomUUID());
        return rawToken;
    }

    // noRollbackFor: the family revocation must be committed even though we throw
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public RotatedToken rotate(String rawToken) {
        RefreshToken current = repository.findByTokenHash(hash(rawToken))
                .orElseThrow(InvalidRefreshTokenException::new);
        Instant now = Instant.now();

        if (current.getRevokedAt() != null) { // reused token
            repository.revokeFamily(current.getFamilyId(), now);
            throw new InvalidRefreshTokenException();
        }
        if (!current.getExpiresAt().isAfter(now)) {
            throw new InvalidRefreshTokenException();
        }

        String newToken = generate();
        RefreshToken next = save(current.getUserId(), newToken, current.getFamilyId());
        current.rotateTo(next.getId(), now);
        return new RotatedToken(current.getUserId(), newToken);
    }

    /** Unknown tokens are ignored, so logout can be repeated safely. */
    @Transactional
    public void revoke(String rawToken) {
        repository.findByTokenHash(hash(rawToken))
                .ifPresent(t -> repository.revokeFamily(t.getFamilyId(), Instant.now()));
    }

    private RefreshToken save(UUID userId, String rawToken, UUID familyId) {
        return repository.save(RefreshToken.builder()
                .userId(userId)
                .tokenHash(hash(rawToken))
                .familyId(familyId)
                .expiresAt(Instant.now().plus(properties.refreshTokenTtl()))
                .build());
    }

    @Transactional
    public void revokeAll(UUID userId) {
        repository.revokeAllByUserId(userId, Instant.now());
    }

    private static String generate() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}