package com.applyDB.module.template.dto;

public record FieldDefinition(
        String id,
        String name,
        FieldType type,
        Boolean required,
        int displayOrder,
        String placeholder,
        Boolean visible,
        FieldConfig config
) {

    public FieldDefinition {
        visible = visible == null ? Boolean.TRUE : visible;
        config = config == null ? FieldConfig.EMPTY : config;
    }
}