package com.applyDB.module.application.dto;

import com.applyDB.module.template.dto.FieldDefinition;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The JSON stored in job_applications.schema_snapshot. The template id is a column, not stored here. */
public record ApplicationSchema(String templateName, Instant capturedAt, List<FieldDefinition> fields) {

    public ApplicationSchema {
        fields = fields == null
                ? List.of()
                : Collections.unmodifiableList(new ArrayList<>(fields));
    }
}