package com.applyDB.module.template.dto;

import java.util.List;
import java.util.UUID;

/** What the application module copies into a new application's snapshot. */
public record TemplateSnapshotSource(UUID id, String name, List<FieldDefinition> fields) {
}