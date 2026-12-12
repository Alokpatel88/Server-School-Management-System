package com.sms.auth.service;

import com.sms.auth.api.dto.AuthResponse;
import com.sms.auth.domain.RefreshToken;
import com.sms.auth.domain.RefreshTokenRepository;
import com.sms.auth.domain.User;
import com.sms.auth.domain.UserRepository;
import com.sms.shared.exception.BusinessException;
import com.sms.shared.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final JwtUtil jwtUtil;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;

    @Transactional
    public AuthResponse issueTokens(User user, String deviceId, String platform) {
        refreshTokenRepository.revokeByUserIdAndDeviceId(user.getId(), deviceId);

        String accessToken = jwtUtil.generateAccessToken(
                user.getId(), user.getEmail(), user.getRole(), user.getSchoolCode());
        String rawRefreshToken = generateOpaqueToken();

        refreshTokenRepository.save(RefreshToken.builder()
                .userId(user.getId())
                .tokenHash(sha256(rawRefreshToken))
                .deviceId(deviceId)
                .platform(platform)
                .expiresAt(Instant.now().plusMillis(jwtUtil.getRefreshExpirationMs()))
                .revoked(false)
                .createdAt(Instant.now())
                .build());

        return new AuthResponse(
                accessToken,
                rawRefreshToken,
                jwtUtil.getAccessExpirationMs(),
                user.getId(),
                user.getEmail(),
                user.getRole(),
                user.getSchoolCode()
        );
    }

    @Transactional
    public AuthResponse rotateRefreshToken(String rawRefreshToken, String deviceId) {
        String hash = sha256(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BusinessException("INVALID_REFRESH_TOKEN", "Invalid refresh token", HttpStatus.UNAUTHORIZED));

        if (existing.isRevoked()) {
            log.warn("Refresh token reuse detected for userId={}. Revoking all sessions.", existing.getUserId());
            refreshTokenRepository.revokeAllByUserId(existing.getUserId());
            throw new BusinessException("TOKEN_REUSE_DETECTED", "Session compromised. Please login again.", HttpStatus.UNAUTHORIZED);
        }

        if (existing.getExpiresAt().isBefore(Instant.now())) {
            existing.setRevoked(true);
            refreshTokenRepository.save(existing);
            throw new BusinessException("REFRESH_TOKEN_EXPIRED", "Refresh token expired. Please login again.", HttpStatus.UNAUTHORIZED);
        }

        if (!existing.getDeviceId().equals(deviceId)) {
            throw new BusinessException("DEVICE_MISMATCH", "Refresh token does not match this device.", HttpStatus.UNAUTHORIZED);
        }

        existing.setRevoked(true);
        refreshTokenRepository.save(existing);

        User user = userRepository.findById(existing.getUserId())
                .filter(u -> u.isEnabled() && !u.isLocked())
                .orElseThrow(() -> new BusinessException("ACCOUNT_DISABLED", "User account is disabled or locked.", HttpStatus.FORBIDDEN));

        return issueTokens(user, existing.getDeviceId(), existing.getPlatform());
    }

    @Transactional
    public void revokeDeviceSession(Long userId, String deviceId) {
        refreshTokenRepository.revokeByUserIdAndDeviceId(userId, deviceId);
    }

    private String generateOpaqueToken() {
        byte[] bytes = new byte[48];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 hashing failed", e);
        }
    }
}
