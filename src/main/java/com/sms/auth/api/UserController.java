package com.sms.auth.api;

import com.sms.auth.api.dto.CreateUserRequest;
import com.sms.auth.api.dto.UpdateUserRequest;
import com.sms.auth.api.dto.UserResponse;
import com.sms.auth.service.UserManagementService;
import com.sms.shared.response.ApiResponse;
import com.sms.shared.response.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Tenant-scoped User & Role Management.
 * Allows SCHOOL_ADMIN and PRINCIPAL to create/edit/toggle logins for
 * PRINCIPAL, SCHOOL_ADMIN, TEACHER, ACCOUNTANT, STUDENT, and PARENT inside their school.
 */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserManagementService userManagementService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        return ApiResponse.ok("User login created", userManagementService.createForCurrentSchool(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<PageResponse<UserResponse>> list(
            @RequestParam(required = false) String role,
            Pageable pageable) {
        return ApiResponse.ok(userManagementService.listForCurrentSchool(role, pageable));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<UserResponse> update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        return ApiResponse.ok("User updated", userManagementService.updateForCurrentSchool(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<UserResponse> toggleStatus(@PathVariable Long id, @RequestParam boolean enabled) {
        return ApiResponse.ok(enabled ? "User activated" : "User deactivated",
                userManagementService.toggleStatusForCurrentSchool(id, enabled));
    }
}
