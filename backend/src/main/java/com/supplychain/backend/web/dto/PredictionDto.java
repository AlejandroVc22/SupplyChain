package com.supplychain.backend.web.dto;

import java.time.LocalDate;

public record PredictionDto(
    String portName,
    String region,
    LocalDate predictionDate,
    double riskScore,
    String riskLevel,
    String primaryDriver,
    String recommendation
) {
}
