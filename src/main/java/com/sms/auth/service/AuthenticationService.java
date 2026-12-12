package com.sms.auth.service;

import com.sms.auth.api.dto.AuthResponse;
import com.sms.auth.api.dto.LoginRequest;
import com.sms.auth.api.dto.RefreshRequest;
import com.sms.auth.api.dto.RegisterDeviceRequest;
import com.sms.auth.domain.User;
import com.sms.auth.domain.UserDevice;
import com.sms.auth.domain.UserDeviceRepository;
import com.sms.auth.domain.UserRepository;
import com.sms.shared.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final UserRepository userRepository;
    private final UserDeviceRepository userDeviceRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new BusinessException("INVALID_CREDENTIALS", "Invalid email or password", HttpStatus.UNAUTHORIZED));

        if (!user.isEnabled() || user.isLocked()) {
            throw new BusinessException("ACCOUNT_LOCKED", "Account is disabled or locked", HttpStatus.FORBIDDEN);
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException("INVALID_CREDENTIALS", "Invalid email or password", HttpStatus.UNAUTHORIZED);
        }

        return tokenService.issueTokens(user, request.deviceId(), request.platform());
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        return tokenService.rotateRefreshToken(request.refreshToken(), request.deviceId());
    }

    @Transactional
    public void logout(Long userId, String deviceId) {
        tokenService.revokeDeviceSession(userId, deviceId);
    }

    @Transactional
    public void registerDeviceToken(Long userId, RegisterDeviceRequest request) {
        UserDevice device = userDeviceRepository.findByUserIdAndDeviceId(userId, request.deviceId())
                .orElseGet(() -> UserDevice.builder()
                        .userId(userId)
                        .deviceId(request.deviceId())
                        .build());

        device.setPlatform(request.platform());
        device.setFcmToken(request.fcmToken());
        device.setUpdatedAt(Instant.now());
        userDeviceRepository.save(device);
    }
}
