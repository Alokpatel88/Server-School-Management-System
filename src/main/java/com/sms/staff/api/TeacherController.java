package com.sms.staff.api;

import com.sms.shared.response.ApiResponse;
import com.sms.shared.response.PageResponse;
import com.sms.staff.api.dto.StaffDto.*;
import com.sms.staff.service.TeacherService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/teachers")
@RequiredArgsConstructor
public class TeacherController {

    private final TeacherService teacherService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<TeacherResponse> create(@Valid @RequestBody CreateTeacherRequest request) {
        return ApiResponse.ok("Teacher added successfully", teacherService.create(request));
    }

    @GetMapping
    public ApiResponse<PageResponse<TeacherResponse>> list(
            @RequestParam(required = false) String status,
            Pageable pageable) {
        return ApiResponse.ok(teacherService.list(status, pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<TeacherResponse> getById(@PathVariable Long id) {
        return ApiResponse.ok(teacherService.getById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<TeacherResponse> update(@PathVariable Long id, @Valid @RequestBody UpdateTeacherRequest request) {
        return ApiResponse.ok("Teacher updated", teacherService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<TeacherResponse> updateStatus(@PathVariable Long id, @RequestParam String status) {
        return ApiResponse.ok("Teacher status updated", teacherService.updateStatus(id, status));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        teacherService.delete(id);
        return ApiResponse.ok("Teacher deleted", null);
    }
}
