package com.supplychain.backend.web.dto;

import java.time.LocalDateTime;

public record ShipmentDto(
    Long id,
    Long portId,
    String portName,
    LocalDateTime arrivalDateTime,
    String cargoType,
    String status
) {
}
