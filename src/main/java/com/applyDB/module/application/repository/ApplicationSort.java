package com.applyDB.module.application.repository;

import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Optional;

/** The only expressions that may reach ORDER BY. */
@RequiredArgsConstructor
public enum ApplicationSort {
    INDEX("index", "a.app_index"),
    COMPANY("company", "lower(a.company)"),
    POSITION("position", "lower(a.position)"),
    APPLIED_DATE("appliedDate", "a.applied_date"),
    STATUS("status", "a.status"),
    TEMPLATE("template", "lower(a.schema_snapshot ->> 'templateName')");

    private final String param;
    private final String expression;

    String expression() {
        return expression;
    }

    public static Optional<ApplicationSort> fromParam(String value) {
        return Arrays.stream(values())
                .filter(sort -> sort.param.equals(value))
                .findFirst();
    }
}