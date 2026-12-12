package com.sms.auth.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RegisterDeviceRequest(
        @NotBlank String deviceId,
        @NotBlank @Pattern(regexp = "WEB|ANDROID|IOS") String platform,
        @NotBlank String fcmToken
) {
}
