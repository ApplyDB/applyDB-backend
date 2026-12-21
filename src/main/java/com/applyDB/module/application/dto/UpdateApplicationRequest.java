package com.applyDB.module.application.dto;

import com.applyDB.module.template.dto.FieldDefinition;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Every property is optional. A missing property means "leave unchanged". */
public record UpdateApplicationRequest(
        @Size(max = 200) String company,
        @Size(max = 200) String position,
        LocalDate appliedDate,
        ApplicationStatus status,
        @Size(max = 5000) String notes,
        Map<String, Object> data,
        List<FieldDefinition> fields
) {
}