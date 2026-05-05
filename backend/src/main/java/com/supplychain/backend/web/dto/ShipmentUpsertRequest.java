package com.supplychain.backend.web.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ShipmentUpsertRequest(
    @NotNull Long portId,
    @NotNull LocalDateTime arrivalDateTime,
    @NotBlank @Size(min = 2, max = 80) String cargoType,
    @NotBlank String status
) {
}
