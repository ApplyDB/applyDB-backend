package com.applyDB.module.application.repository;

import com.applyDB.module.application.dto.ApplicationStatus;

/** One row of the grouped count query. Private to the application module. */
public record StatusCount(ApplicationStatus status, Long count) {
}