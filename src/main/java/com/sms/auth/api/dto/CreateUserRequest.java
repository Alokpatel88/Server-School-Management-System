package com.sms.auth.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateUserRequest(
        @NotBlank String username,
        @NotBlank @Email String email,
        @NotBlank String password,
        @NotBlank
        @Pattern(regexp = "PRINCIPAL|SCHOOL_ADMIN|TEACHER|ACCOUNTANT|STUDENT|PARENT",
                message = "Role must be PRINCIPAL, SCHOOL_ADMIN, TEACHER, ACCOUNTANT, STUDENT, or PARENT")
        String role
) {}
