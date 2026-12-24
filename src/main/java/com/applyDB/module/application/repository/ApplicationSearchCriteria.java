package com.applyDB.module.application.repository;

import com.applyDB.module.application.dto.ApplicationStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Already validated search input. Null means "no filter". */
public record ApplicationSearchCriteria(
        UUID userId,
        String q,
        String company,
        List<ApplicationStatus> statuses,
        LocalDate from,
        LocalDate to,
        ApplicationSort sort,
        boolean ascending
) {
}