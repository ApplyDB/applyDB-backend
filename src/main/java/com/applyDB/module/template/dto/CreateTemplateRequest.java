package com.applyDB.module.template.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateTemplateRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 2000) String description,
        @Valid @Size(max = 50) List<CreateFieldRequest> fields
) {
}