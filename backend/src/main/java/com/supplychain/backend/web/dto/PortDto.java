package com.supplychain.backend.web.dto;

public record PortDto(
    Long id,
    String name,
    int maxCapacity,
    int currentCapacity,
    double occupancyPct,
    double avgUnloadHours
) {
}
