package com.sms.academic.api;

import com.sms.academic.api.dto.AcademicDto.*;
import com.sms.academic.service.ExamService;
import com.sms.shared.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/exams")
@RequiredArgsConstructor
public class ExamController {

    private final ExamService examService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<ExamResponse> create(@Valid @RequestBody ExamRequest request) {
        return ApiResponse.ok("Exam created", examService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<ExamResponse> update(@PathVariable Long id, @Valid @RequestBody ExamRequest request) {
        return ApiResponse.ok("Exam updated", examService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<ExamResponse> updateStatus(@PathVariable Long id, @RequestParam String status) {
        return ApiResponse.ok("Exam status updated", examService.updateStatus(id, status));
    }

    @GetMapping
    public ApiResponse<List<ExamResponse>> list(
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) String classCode) {
        return ApiResponse.ok(examService.list(academicYearId, classCode));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        examService.delete(id);
        return ApiResponse.ok("Exam deleted", null);
    }
}
