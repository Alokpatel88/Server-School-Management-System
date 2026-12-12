package com.sms.auth.service;

import com.sms.auth.UserInternalApi;
import com.sms.auth.api.dto.CreateUserRequest;
import com.sms.auth.api.dto.UpdateUserRequest;
import com.sms.auth.api.dto.UserResponse;
import com.sms.auth.domain.User;
import com.sms.auth.domain.UserRepository;
import com.sms.shared.exception.BusinessException;
import com.sms.shared.exception.ResourceNotFoundException;
import com.sms.shared.response.PageResponse;
import com.sms.shared.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class UserManagementService implements UserInternalApi {

    private static final Pattern STRONG_PASSWORD = Pattern.compile(
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&#^()_+\\-=]).{8,100}$"
    );
    private static final Set<String> TENANT_ROLES = Set.of(
            "PRINCIPAL", "SCHOOL_ADMIN", "TEACHER", "ACCOUNTANT", "STUDENT", "PARENT"
    );

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public Long createSchoolAdmin(String schoolCode, String username, String email, String rawPassword) {
        return createTenantUser(schoolCode, username, email, rawPassword, "SCHOOL_ADMIN");
    }

    @Override
    @Transactional
    public Long createTenantUser(String schoolCode, String username, String email, String rawPassword, String role) {
        validatePasswordPolicy(rawPassword);
        String normalizedRole = role.trim().toUpperCase();
        if (!TENANT_ROLES.contains(normalizedRole)) {
            throw new BusinessException("INVALID_ROLE", "Unsupported school role: " + role, HttpStatus.BAD_REQUEST);
        }
        if (userRepository.existsByEmailIgnoreCase(email.trim())) {
            throw new BusinessException("EMAIL_ALREADY_EXISTS", "User already exists with email: " + email, HttpStatus.CONFLICT);
        }

        User user = userRepository.save(User.builder()
                .schoolCode(schoolCode.trim().toLowerCase())
                .username(username.trim())
                .email(email.trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(rawPassword))
                .role(normalizedRole)
                .enabled(true)
                .locked(false)
                .build());

        return user.getId();
    }

    @Override
    @Transactional
    public void setUserEnabled(Long userId, boolean enabled) {
        if (userId == null) return;
        userRepository.findById(userId).ifPresent(u -> {
            u.setEnabled(enabled);
            userRepository.save(u);
        });
    }

    @Transactional
    public UserResponse createForCurrentSchool(CreateUserRequest req) {
        String schoolCode = requireTenantSchoolCode();
        Long id = createTenantUser(schoolCode, req.username(), req.email(), req.password(), req.role());
        return UserResponse.from(userRepository.findById(id).orElseThrow());
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listForCurrentSchool(String role, Pageable pageable) {
        String schoolCode = requireTenantSchoolCode();
        Page<User> page = (role != null && !role.isBlank())
                ? userRepository.findBySchoolCodeAndRole(schoolCode, role.trim().toUpperCase(), pageable)
                : userRepository.findBySchoolCode(schoolCode, pageable);
        return PageResponse.from(page.map(UserResponse::from));
    }

    @Transactional
    public UserResponse updateForCurrentSchool(Long userId, UpdateUserRequest req) {
        String schoolCode = requireTenantSchoolCode();
        User user = userRepository.findById(userId)
                .filter(u -> u.getSchoolCode().equalsIgnoreCase(schoolCode))
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        user.setUsername(req.username().trim());
        user.setRole(req.role().trim().toUpperCase());
        user.setEnabled(req.enabled());
        user.setLocked(req.locked());
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserResponse toggleStatusForCurrentSchool(Long userId, boolean enabled) {
        String schoolCode = requireTenantSchoolCode();
        User user = userRepository.findById(userId)
                .filter(u -> u.getSchoolCode().equalsIgnoreCase(schoolCode))
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        user.setEnabled(enabled);
        return UserResponse.from(userRepository.save(user));
    }

    public void validatePasswordPolicy(String rawPassword) {
        if (rawPassword == null || !STRONG_PASSWORD.matcher(rawPassword).matches()) {
            throw new BusinessException(
                    "WEAK_PASSWORD",
                    "Password must be 8+ characters with uppercase, lowercase, digit, and special character.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private String requireTenantSchoolCode() {
        String tenant = TenantContext.getCurrentTenant();
        if (tenant == null || tenant.isBlank() || TenantContext.PUBLIC_SCHEMA.equalsIgnoreCase(tenant)) {
            throw new BusinessException("TENANT_REQUIRED", "School tenant context required for user management", HttpStatus.BAD_REQUEST);
        }
        return tenant;
    }
}
