package com.supplychain.backend.web.dto;

public record PortInsightDto(
    Long portId,
    String portName,
    double occupancyPct,
    double pressurePct,
    long arrivalsNext24h,
    long activeShipments,
    double estimatedWaitHours,
    double congestionProbabilityPct,
    double estimatedCongestionInHours,
    String status,
    String alert
) {
}

