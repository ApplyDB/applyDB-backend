package com.applyDB.infrastructure.ratelimit;

import com.applyDB.common.exception.TooManyRequestsException;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class RateLimiter {

    private final Map<RateLimitRule, RateLimitProperties.Limit> limits = new EnumMap<>(RateLimitRule.class);
    private final Map<RateLimitRule, Cache<String, Bucket>> buckets = new EnumMap<>(RateLimitRule.class);

    public RateLimiter(RateLimitProperties properties) {
        for (RateLimitRule rule : RateLimitRule.values()) {
            RateLimitProperties.Limit limit = properties.rules().get(rule);
            if (limit == null) {
                throw new IllegalStateException("Missing rate limit for " + rule);
            }
            limits.put(rule, limit);
            // a bucket idle for a whole period is full again, so it is safe to drop
            buckets.put(rule, Caffeine.newBuilder()
                    .expireAfterAccess(limit.period())
                    .maximumSize(10_000)
                    .build());
        }
    }

    public void consume(RateLimitRule rule, String key) {
        Bucket bucket = buckets.get(rule).get(key, k -> newBucket(limits.get(rule)));
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        if (!probe.isConsumed()) {
            throw new TooManyRequestsException(
                    Math.ceilDiv(probe.getNanosToWaitForRefill(), 1_000_000_000L));
        }
    }

    private Bucket newBucket(RateLimitProperties.Limit limit) {
        return Bucket.builder()
                .addLimit(l -> l.capacity(limit.capacity())
                        .refillGreedy(limit.capacity(), limit.period()))
                .build();
    }

    /** Gives a token back, for attempts that turned out to be legitimate. */
    public void refund(RateLimitRule rule, String key) {
        Bucket bucket = buckets.get(rule).getIfPresent(key);
        if (bucket != null) {
            bucket.addTokens(1);
        }
    }
}