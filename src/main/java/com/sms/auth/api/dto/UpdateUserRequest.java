package com.sms.auth.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateUserRequest(
        @NotBlank String username,
        @NotBlank
        @Pattern(regexp = "PRINCIPAL|SCHOOL_ADMIN|TEACHER|ACCOUNTANT|STUDENT|PARENT",
                message = "Role must be PRINCIPAL, SCHOOL_ADMIN, TEACHER, ACCOUNTANT, STUDENT, or PARENT")
        String role,
        boolean enabled,
        boolean locked
) {}
