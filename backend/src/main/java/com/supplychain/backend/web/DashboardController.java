package com.supplychain.backend.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.supplychain.backend.service.DashboardService;
import com.supplychain.backend.service.PredictionService;
import com.supplychain.backend.web.dto.DashboardOverviewResponse;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final DashboardService dashboardService;
    private final PredictionService predictionService;

    public DashboardController(DashboardService dashboardService, PredictionService predictionService) {
        this.dashboardService = dashboardService;
        this.predictionService = predictionService;
    }

    @GetMapping("/overview")
    public DashboardOverviewResponse overview() {
        return dashboardService.getOverview();
    }

    @PostMapping("/rebuild-predictions")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void rebuildPredictions() {
        predictionService.rebuildPredictions();
    }
}
