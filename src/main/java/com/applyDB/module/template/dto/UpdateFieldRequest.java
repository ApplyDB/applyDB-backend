package com.applyDB.module.template.dto;

import jakarta.validation.constraints.Size;

public record UpdateFieldRequest(
        @Size(max = 100) String name,
        FieldType type,
        Boolean required,
        @Size(max = 255) String placeholder,
        Boolean visible,
        FieldConfig config
) {
}