package com.sms.auth.api.dto;

import com.sms.auth.domain.User;

import java.time.Instant;

public record UserResponse(
        Long id,
        String schoolCode,
        String username,
        String email,
        String role,
        boolean enabled,
        boolean locked,
        Instant createdAt
) {
    public static UserResponse from(User u) {
        return new UserResponse(
                u.getId(), u.getSchoolCode(), u.getUsername(), u.getEmail(),
                u.getRole(), u.isEnabled(), u.isLocked(), u.getCreatedAt()
        );
    }
}
