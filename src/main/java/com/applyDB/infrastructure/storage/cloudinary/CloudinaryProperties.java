package com.applyDB.infrastructure.storage.cloudinary;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.storage.cloudinary")
public record CloudinaryProperties(
        @NotBlank String cloudName,
        @NotBlank String apiKey,
        @NotBlank String apiSecret,
        @NotBlank String folder) {

    /** Keeps the secret out of logs. */
    @Override
    public String toString() {
        return "CloudinaryProperties[cloudName=" + cloudName + ", folder=" + folder + "]";
    }
}