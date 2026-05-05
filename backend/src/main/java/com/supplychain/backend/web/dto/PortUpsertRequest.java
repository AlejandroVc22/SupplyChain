package com.supplychain.backend.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PortUpsertRequest(
    @NotBlank @Size(min = 3, max = 120) String name,
    @NotNull @Min(1) @Max(1000000) Integer maxCapacity,
    @NotNull @Min(0) @Max(1000000) Integer currentCapacity,
    @NotNull @Min(0) @Max(10000) Double avgUnloadHours
) {
}
