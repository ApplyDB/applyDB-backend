package com.applyDB.config.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.security")
public record SecurityProperties(
        @NotBlank String jwtSecret,      // Base64, at least 32 bytes
        @NotNull Duration accessTokenTtl,
        @NotBlank String frontendUrl,
        @NotNull Duration refreshTokenTtl,
        boolean cookieSecure) {
}
