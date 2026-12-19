package com.applyDB.module.template.dto;

import java.math.BigDecimal;
import java.util.List;

public record FieldConfig(List<String> options, BigDecimal min, BigDecimal max) {

    public static final FieldConfig EMPTY = new FieldConfig(List.of(), null, null);

    public FieldConfig {
        options = options == null ? List.of() : List.copyOf(options);
    }
}