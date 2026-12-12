package com.sms.auth.api;

import com.sms.auth.api.dto.AppConfigResponse;
import com.sms.shared.response.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public")
public class AppConfigController {

    @Value("${app.mobile.min-android-version:1.0.0}")
    private String minAndroidVersion;

    @Value("${app.mobile.min-ios-version:1.0.0}")
    private String minIosVersion;

    @Value("${app.mobile.maintenance-mode:false}")
    private boolean maintenanceMode;

    @GetMapping("/app-config")
    public ApiResponse<AppConfigResponse> getAppConfig() {
        return ApiResponse.ok(new AppConfigResponse(minAndroidVersion, minIosVersion, maintenanceMode));
    }
}
