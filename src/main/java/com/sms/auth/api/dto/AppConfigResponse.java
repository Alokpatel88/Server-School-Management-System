package com.sms.auth.api.dto;

public record AppConfigResponse(
        String minAndroidVersion,
        String minIosVersion,
        boolean maintenanceMode
) {
}
