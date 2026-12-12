package com.sms.school.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OnboardSchoolRequest(
        @NotBlank
        @Pattern(regexp = "^[a-z0-9_]{2,33}$", message = "School code must be 2-33 lowercase letters, digits, or underscores")
        String schoolCode,
        @NotBlank String name,
        @Email String email,
        String phone,
        String address,
        @NotBlank String adminUsername,
        @NotBlank @Email String adminEmail,
        @NotBlank String adminPassword
) {
}
