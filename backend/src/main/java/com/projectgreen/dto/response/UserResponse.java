package com.projectgreen.dto.response;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID uuid,
        String email,
        String fullName,
        String role,
        Instant createdAt
) {}
