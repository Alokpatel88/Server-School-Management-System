package com.sms.student.api;

import com.sms.shared.response.ApiResponse;
import com.sms.shared.response.PageResponse;
import com.sms.student.api.dto.*;
import com.sms.student.service.StudentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<StudentResponse> enroll(@Valid @RequestBody CreateStudentRequest request) {
        return ApiResponse.ok("Student enrolled successfully", studentService.enrollStudent(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<StudentResponse> getById(@PathVariable Long id) {
        return ApiResponse.ok(studentService.getById(id));
    }

    @GetMapping("/{id}/overview")
    public ApiResponse<StudentOverviewResponse> getOverview(@PathVariable Long id) {
        return ApiResponse.ok(studentService.getOverview(id));
    }

    @GetMapping
    public ApiResponse<PageResponse<StudentResponse>> list(
            @RequestParam(required = false) String classId,
            @RequestParam(required = false) String batchName,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            Pageable pageable) {
        return ApiResponse.ok(studentService.list(classId, batchName, status, search, pageable));
    }

    @GetMapping("/class/{classCode}")
    public ApiResponse<PageResponse<StudentResponse>> listByClass(
            @PathVariable String classCode,
            @RequestParam(required = false) String section,
            @RequestParam(required = false) String status,
            Pageable pageable) {
        return ApiResponse.ok(studentService.listByClass(classCode, section, status, pageable));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<StudentResponse> update(@PathVariable Long id, @Valid @RequestBody UpdateStudentRequest request) {
        return ApiResponse.ok("Student updated", studentService.update(id, request));
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<StudentResponse> deactivate(
            @PathVariable Long id,
            @RequestBody(required = false) DeactivateStudentRequest request) {
        return ApiResponse.ok("Student deactivated", studentService.deactivate(id, request));
    }

    @PatchMapping("/{id}/reactivate")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<StudentResponse> reactivate(
            @PathVariable Long id,
            @RequestParam(required = false) String classId,
            @RequestParam(required = false) String section) {
        return ApiResponse.ok("Student reactivated", studentService.reactivate(id, classId, section));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        studentService.softDelete(id);
        return ApiResponse.ok("Student deleted", null);
    }
}
