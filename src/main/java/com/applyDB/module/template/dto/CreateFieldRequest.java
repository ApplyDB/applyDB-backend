package com.applyDB.module.template.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateFieldRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull FieldType type,
        Boolean required,
        @Size(max = 255) String placeholder,
        Boolean visible,
        FieldConfig config
) {
    public CreateFieldRequest {
        required = required == null ? Boolean.FALSE : required;
    }
}