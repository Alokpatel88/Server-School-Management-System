package com.sms.auth.api;

import com.sms.auth.api.dto.AuthResponse;
import com.sms.auth.api.dto.LoginRequest;
import com.sms.auth.api.dto.RefreshRequest;
import com.sms.auth.api.dto.RegisterDeviceRequest;
import com.sms.auth.service.AuthenticationService;
import com.sms.shared.response.ApiResponse;
import io.jsonwebtoken.Claims;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationService authenticationService;

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok("Login successful", authenticationService.login(request));
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ApiResponse.ok("Token refreshed", authenticationService.refresh(request));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@RequestParam String deviceId, Authentication authentication) {
        Long userId = extractUserId(authentication);
        authenticationService.logout(userId, deviceId);
        return ApiResponse.ok("Logged out successfully", null);
    }

    @PostMapping("/device-token")
    public ApiResponse<Void> registerDeviceToken(@Valid @RequestBody RegisterDeviceRequest request,
                                                 Authentication authentication) {
        Long userId = extractUserId(authentication);
        authenticationService.registerDeviceToken(userId, request);
        return ApiResponse.ok("Device token registered", null);
    }

    private Long extractUserId(Authentication authentication) {
        Claims claims = (Claims) authentication.getDetails();
        // Use Number cast because JJWT deserializes small JSON numbers as Integer
        return ((Number) claims.get("uid")).longValue();
    }
}
