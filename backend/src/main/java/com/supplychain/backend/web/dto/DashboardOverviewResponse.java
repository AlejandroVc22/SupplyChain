package com.supplychain.backend.web.dto;

import java.util.List;

public record DashboardOverviewResponse(
    OverviewKpisDto kpis,
    List<PredictionDto> predictions,
    List<PortStatusDto> ports
) {
}
