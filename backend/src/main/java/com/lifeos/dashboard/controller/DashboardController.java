package com.lifeos.dashboard.controller;

import com.lifeos.common.ApiResponse;
import com.lifeos.dashboard.dto.DashboardDtos;
import com.lifeos.dashboard.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {
    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/overview")
    public ApiResponse<DashboardDtos.DashboardOverview> overview() {
        return ApiResponse.ok(dashboardService.getOverview());
    }
}
