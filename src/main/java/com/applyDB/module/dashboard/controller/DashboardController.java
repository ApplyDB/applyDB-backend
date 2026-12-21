package com.applyDB.module.dashboard.controller;

import com.applyDB.infrastructure.security.AuthPrincipal;
import com.applyDB.module.dashboard.dto.DashboardStatsResponse;
import com.applyDB.module.dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/stats")
    public DashboardStatsResponse stats(@AuthenticationPrincipal AuthPrincipal principal) {
        return dashboardService.getStats(principal.id());
    }
}