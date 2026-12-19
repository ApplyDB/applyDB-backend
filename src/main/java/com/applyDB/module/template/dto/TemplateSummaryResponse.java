package com.applyDB.module.template.dto;

import java.time.Instant;
import java.util.UUID;

public record TemplateSummaryResponse(
        UUID id,
        String name,
        String description,
        boolean defaultTemplate,
        int fieldCount,
        Instant createdAt,
        Instant updatedAt
) {
}