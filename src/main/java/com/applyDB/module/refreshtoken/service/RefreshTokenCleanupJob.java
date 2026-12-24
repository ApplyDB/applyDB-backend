package com.applyDB.module.refreshtoken.service;

import com.applyDB.module.refreshtoken.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class RefreshTokenCleanupJob {

    private static final int BATCH_SIZE = 1000;

    private final RefreshTokenRepository refreshTokenRepository;

    @Scheduled(fixedDelayString = "${app.refresh-tokens.cleanup-delay:PT1H}")
    public void deleteExpiredTokens() {
        Instant cutoff = Instant.now();
        int total = 0;
        int deleted;

        do {
            deleted = refreshTokenRepository.deleteExpiredBatch(cutoff, BATCH_SIZE);
            total += deleted;
        } while (deleted == BATCH_SIZE);

        if (total > 0) {
            log.info("Deleted {} expired refresh tokens", total);
        }
    }
}