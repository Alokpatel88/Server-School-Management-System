package com.sms.student.api;

import com.sms.shared.response.ApiResponse;
import com.sms.shared.response.PageResponse;
import com.sms.student.api.dto.SchoolClassRequest;
import com.sms.student.api.dto.SchoolClassResponse;
import com.sms.student.api.dto.StudentResponse;
import com.sms.student.service.SchoolClassService;
import com.sms.student.service.StudentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Dynamic Class Management + Class-wise Student Endpoints.
 * Every class created (1, 2, ..., 12, NURSERY) automatically exposes:
 *   GET /api/v1/classes/{classCode}/students
 * returning ONLY students belonging to that class (with optional section & status filter).
 */
@RestController
@RequestMapping("/api/v1/classes")
@RequiredArgsConstructor
public class ClassController {

    private final SchoolClassService classService;
    private final StudentService studentService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<SchoolClassResponse> create(@Valid @RequestBody SchoolClassRequest request) {
        return ApiResponse.ok("Class created", classService.create(request));
    }

    @PostMapping("/seed-defaults")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<List<SchoolClassResponse>> seedDefaults(
            @RequestParam(defaultValue = "1") int fromClass,
            @RequestParam(defaultValue = "12") int toClass,
            @RequestParam(required = false) Long academicYearId) {
        return ApiResponse.ok("Default classes seeded", classService.seedDefaultClasses(fromClass, toClass, academicYearId));
    }

    @GetMapping
    public ApiResponse<List<SchoolClassResponse>> list() {
        return ApiResponse.ok(classService.listAll());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<SchoolClassResponse> update(@PathVariable Long id, @Valid @RequestBody SchoolClassRequest request) {
        return ApiResponse.ok("Class updated", classService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<SchoolClassResponse> toggleStatus(@PathVariable Long id, @RequestParam boolean active) {
        return ApiResponse.ok("Class status updated", classService.setActive(id, active));
    }

    @GetMapping("/{classCode}/students")
    public ApiResponse<PageResponse<StudentResponse>> getStudentsOfClass(
            @PathVariable String classCode,
            @RequestParam(required = false) String section,
            @RequestParam(defaultValue = "ACTIVE") String status,
            Pageable pageable) {
        return ApiResponse.ok(studentService.listByClass(classCode, section, status, pageable));
    }

    @PostMapping("/seed-selected")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<List<SchoolClassResponse>> seedSelected(
            @RequestBody List<String> classCodes,
            @RequestParam(defaultValue = "A") String section,
            @RequestParam(required = false) Long academicYearId) {
        return ApiResponse.ok("Selected classes seeded", classService.seedSelectedClasses(classCodes, section, academicYearId));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        classService.delete(id);
        return ApiResponse.ok("Class deleted", null);
    }
}
