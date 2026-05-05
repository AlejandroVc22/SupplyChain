package com.supplychain.backend.web.dto;

import java.time.LocalDate;

public record OccupancyTrendPointDto(
    LocalDate date,
    String portName,
    double occupancyPct
) {
}
