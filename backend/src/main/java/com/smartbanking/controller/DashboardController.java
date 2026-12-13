package com.smartbanking.controller;

import com.smartbanking.dto.DashboardSummaryDto;
import com.smartbanking.service.DashboardAndReportService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardAndReportService dashboardAndReportService;

    public DashboardController(DashboardAndReportService dashboardAndReportService) {
        this.dashboardAndReportService = dashboardAndReportService;
    }

    @GetMapping
    public ResponseEntity<DashboardSummaryDto> getDashboard() {
        return ResponseEntity.ok(dashboardAndReportService.getUserDashboard());
    }
}
