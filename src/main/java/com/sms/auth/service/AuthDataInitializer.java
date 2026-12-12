package com.sms.auth.service;

import com.sms.auth.domain.User;
import com.sms.auth.domain.UserRepository;
import com.sms.shared.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthDataInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap.super-admin-email:superadmin@sms.local}")
    private String superAdminEmail;

    @Value("${app.bootstrap.super-admin-password:SuperAdmin@123}")
    private String superAdminPassword;

    @Override
    public void run(ApplicationArguments args) {
        if (!userRepository.existsByRole("SUPER_ADMIN")) {
            userRepository.save(User.builder()
                    .schoolCode(TenantContext.PUBLIC_SCHEMA)
                    .username("Super Admin")
                    .email(superAdminEmail.toLowerCase())
                    .passwordHash(passwordEncoder.encode(superAdminPassword))
                    .role("SUPER_ADMIN")
                    .enabled(true)
                    .locked(false)
                    .build());
            log.info("Bootstrapped default SUPER_ADMIN account: {}", superAdminEmail);
        }
    }
}
