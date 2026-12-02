package com.projectgreen.dto.response;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        UserResponse user
) {
    public AuthResponse(String token, long expiresInMs, UserResponse user) {
        this(token, "Bearer", expiresInMs, user);
    }
}
