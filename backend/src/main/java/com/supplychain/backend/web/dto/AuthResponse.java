package com.supplychain.backend.web.dto;

import java.time.Instant;

public record AuthResponse(
    String token,
    String fullName,
    String role,
    Instant expiresAt
) {
}
