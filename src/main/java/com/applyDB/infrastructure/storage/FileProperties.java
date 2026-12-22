package com.applyDB.infrastructure.storage;

import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.files")
public record FileProperties(
        @NotNull DataSize maxSize,
        @NotNull Duration urlTtl,
        @NotNull Duration unattachedTtl,
        @NotNull Duration cleanupDelay) {
}