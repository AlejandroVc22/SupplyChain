package com.supplychain.backend.web.dto;

public record PortStatusDto(
    Long portId,
    String portName,
    int maxCapacity,
    int currentCapacity,
    int remainingCapacity,
    double occupancyPct,
    double pressurePct,
    double estimatedWaitHours,
    long activeShipments,
    String status,
    String alert
) {
}
