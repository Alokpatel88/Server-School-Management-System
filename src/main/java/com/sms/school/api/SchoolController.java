package com.sms.school.api;

import com.sms.school.api.dto.OnboardSchoolRequest;
import com.sms.school.api.dto.SchoolResponse;
import com.sms.school.api.dto.UpdateSchoolRequest;
import com.sms.school.service.SchoolOnboardingService;
import com.sms.shared.response.ApiResponse;
import com.sms.shared.response.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/schools")
@RequiredArgsConstructor
public class SchoolController {

    private final SchoolOnboardingService onboardingService;

    @PostMapping("/onboard")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<SchoolResponse> onboard(@Valid @RequestBody OnboardSchoolRequest request) {
        return ApiResponse.ok("School onboarded successfully", onboardingService.onboardSchool(request));
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<PageResponse<SchoolResponse>> list(Pageable pageable) {
        return ApiResponse.ok(onboardingService.listSchools(pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<SchoolResponse> getById(@PathVariable Long id) {
        return ApiResponse.ok(onboardingService.getById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<SchoolResponse> update(@PathVariable Long id, @Valid @RequestBody UpdateSchoolRequest request) {
        return ApiResponse.ok("School updated", onboardingService.updateSchool(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<SchoolResponse> updateStatus(@PathVariable Long id, @RequestParam String status) {
        return ApiResponse.ok("School status updated", onboardingService.updateStatus(id, status));
    }
}
