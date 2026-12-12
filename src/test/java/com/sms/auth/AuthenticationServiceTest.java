package com.sms.auth;

import com.sms.auth.api.dto.AuthResponse;
import com.sms.auth.api.dto.LoginRequest;
import com.sms.auth.domain.User;
import com.sms.auth.domain.UserDeviceRepository;
import com.sms.auth.domain.UserRepository;
import com.sms.auth.service.AuthenticationService;
import com.sms.auth.service.TokenService;
import com.sms.shared.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserDeviceRepository userDeviceRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private TokenService tokenService;

    @InjectMocks
    private AuthenticationService authenticationService;

    @Test
    void loginSuccessReturnsTokens() {
        User user = User.builder()
                .id(1L).email("admin@dps.com").passwordHash("hashed")
                .role("SCHOOL_ADMIN").schoolCode("dps_noida").enabled(true).locked(false)
                .build();
        LoginRequest req = new LoginRequest("admin@dps.com", "Secret@123", "dev-1", "ANDROID");
        AuthResponse expected = new AuthResponse("access", "refresh", 900000L, 1L, "admin@dps.com", "SCHOOL_ADMIN", "dps_noida");

        when(userRepository.findByEmailIgnoreCase("admin@dps.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Secret@123", "hashed")).thenReturn(true);
        when(tokenService.issueTokens(user, "dev-1", "ANDROID")).thenReturn(expected);

        AuthResponse result = authenticationService.login(req);
        assertThat(result.accessToken()).isEqualTo("access");
        assertThat(result.schoolCode()).isEqualTo("dps_noida");
    }

    @Test
    void loginRejectsLockedUser() {
        User user = User.builder()
                .id(2L).email("locked@dps.com").passwordHash("hashed")
                .role("TEACHER").schoolCode("dps_noida").enabled(true).locked(true)
                .build();
        when(userRepository.findByEmailIgnoreCase("locked@dps.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authenticationService.login(
                new LoginRequest("locked@dps.com", "Secret@123", "dev-1", "WEB")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("disabled or locked");
    }

    @Test
    void loginRejectsWrongPassword() {
        User user = User.builder()
                .id(3L).email("user@dps.com").passwordHash("hashed")
                .role("PARENT").schoolCode("dps_noida").enabled(true).locked(false)
                .build();
        when(userRepository.findByEmailIgnoreCase("user@dps.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPass", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authenticationService.login(
                new LoginRequest("user@dps.com", "WrongPass", "dev-1", "IOS")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Invalid email or password");
    }
}
