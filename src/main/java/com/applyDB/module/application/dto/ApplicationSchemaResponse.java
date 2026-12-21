package com.applyDB.module.application.dto;

import com.applyDB.module.template.dto.FieldDefinition;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ApplicationSchemaResponse(
        UUID templateId,
        String templateName,
        Instant capturedAt,
        List<FieldDefinition> fields
) {
}