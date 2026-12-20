package com.applyDB.module.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public record CreateApplicationRequest(
        @NotNull UUID templateId,
        @NotBlank @Size(max = 200) String company,
        @NotBlank @Size(max = 200) String position,
        @NotNull LocalDate appliedDate,
        ApplicationStatus status,
        @Size(max = 5000) String notes,
        Map<String, Object> data
) {

    public CreateApplicationRequest {
        status = status == null ? ApplicationStatus.APPLIED : status;
        // Map.copyOf would reject the null values that FILE fields use.
        data = data == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(data));
    }
}