package com.sms.auth.api.dto;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        long expiresInMs,
        Long userId,
        String email,
        String role,
        String schoolCode
) {
}
