package com.applyDB.module.dashboard.dto;

import java.util.Map;

/** Same shape as the frontend DashboardStats type. byStatus is keyed by the status labels. */
public record DashboardStatsResponse(
        long totalApplications,
        long templates,
        long inProgress,
        long offers,
        Map<String, Long> byStatus
) {
}