package com.applyDB.module.dashboard.service;

import com.applyDB.module.application.dto.ApplicationStatus;
import com.applyDB.module.application.service.ApplicationService;
import com.applyDB.module.dashboard.dto.DashboardStatsResponse;
import com.applyDB.module.template.service.TemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ApplicationService applicationService;
    private final TemplateService templateService;

    @Transactional(readOnly = true)
    public DashboardStatsResponse getStats(UUID userId) {
        Map<ApplicationStatus, Long> counts = applicationService.countByStatus(userId);

        long total = counts.values().stream().mapToLong(Long::longValue).sum();
        long inProgress = counts.get(ApplicationStatus.APPLIED)
                + counts.get(ApplicationStatus.ASSESSMENT)
                + counts.get(ApplicationStatus.INTERVIEW);

        // Keys are the labels the frontend uses (Applied, not APPLIED), in enum order.
        Map<String, Long> byStatus = new LinkedHashMap<>();
        counts.forEach((status, count) -> byStatus.put(status.label(), count));

        return new DashboardStatsResponse(
                total,
                templateService.count(userId),
                inProgress,
                counts.get(ApplicationStatus.OFFER),
                byStatus);
    }
}