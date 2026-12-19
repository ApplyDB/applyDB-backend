package com.applyDB.module.template.dto;

import java.time.Instant;
import java.util.UUID;

public record TemplateResponse(
        UUID id,
        String name,
        String description,
        boolean defaultTemplate,
        TemplateStructure structure,
        Long version,
        Instant createdAt,
        Instant updatedAt
) {
}