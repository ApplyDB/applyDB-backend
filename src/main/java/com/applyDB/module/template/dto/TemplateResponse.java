package com.applyDB.module.template.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TemplateResponse(
        UUID id,
        UUID ownerId,
        String name,
        String description,
        List<FieldDefinition> fields,
        boolean defaultTemplate,
        Long version,
        Instant createdAt,
        Instant updatedAt
) {
}