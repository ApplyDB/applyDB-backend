package com.applyDB.infrastructure.ratelimit;

import java.time.Duration;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.rate-limit")
public record RateLimitProperties(Map<RateLimitRule, Limit> rules) {

    public record Limit(int capacity, Duration period) {
    }
}