package com.applyDB.module.template.dto;

import jakarta.validation.constraints.Size;

public record UpdateTemplateRequest(
        @Size(max = 100) String name,
        @Size(max = 2000) String description
) {
}