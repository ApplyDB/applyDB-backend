package com.applyDB.module.template.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Same shape as the frontend TemplateField. Null properties are left out of the JSON,
 * because the frontend reads a missing min/max/options differently from a null one.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FieldDefinition(
        String id,
        String name,
        FieldType type,
        Boolean required,
        String placeholder,
        Integer maxLength,
        BigDecimal min,
        BigDecimal max,
        List<SelectOption> options
) {

    public FieldDefinition {
        required = required != null && required;
        options = options == null ? null : Collections.unmodifiableList(new ArrayList<>(options));
    }
}