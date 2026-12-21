package com.applyDB.module.template.dto;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public record TemplateStructure(List<FieldDefinition> fields) {

    public static final TemplateStructure EMPTY = new TemplateStructure(List.of());

    public TemplateStructure {
        fields = fields == null
                ? List.of()
                : Collections.unmodifiableList(new ArrayList<>(fields));
    }
}