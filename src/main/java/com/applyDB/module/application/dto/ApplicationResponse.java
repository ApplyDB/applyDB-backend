package com.applyDB.module.application.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/** Same shape as the frontend Application type. */
public record ApplicationResponse(
        UUID id,
        UUID ownerId,
        int index,
        String company,
        String position,
        LocalDate appliedDate,
        ApplicationStatus status,
        String notes,
        ApplicationSchemaResponse schema,
        Map<String, Object> data,
        Instant createdAt,
        Instant updatedAt
) {

    public ApplicationResponse withData(Map<String, Object> newData) {
        return new ApplicationResponse(id, ownerId, index, company, position, appliedDate,
                status, notes, schema, newData, createdAt, updatedAt);
    }
}