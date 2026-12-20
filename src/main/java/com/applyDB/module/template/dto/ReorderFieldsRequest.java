package com.applyDB.module.template.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ReorderFieldsRequest(@NotNull List<String> fieldIds) {
}