package com.sms.auth.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password,
        @NotBlank String deviceId,
        @NotBlank @Pattern(regexp = "WEB|ANDROID|IOS", message = "Platform must be WEB, ANDROID, or IOS")
        String platform
) {
}
