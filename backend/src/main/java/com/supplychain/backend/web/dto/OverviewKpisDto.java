package com.supplychain.backend.web.dto;

public record OverviewKpisDto(
    int monitoredPorts,
    int criticalPorts,
    double avgRiskScore,
    String topRiskPort
) {
}
