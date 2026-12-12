package com.sms.academic.api;

import com.sms.academic.api.dto.AcademicDto.*;
import com.sms.academic.service.SubjectService;
import com.sms.shared.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/subjects")
@RequiredArgsConstructor
public class SubjectController {

    private final SubjectService subjectService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<SubjectResponse> create(@Valid @RequestBody SubjectRequest request) {
        return ApiResponse.ok("Subject added", subjectService.create(request));
    }

    /** Auto-adds default Indian curriculum subjects for any class */
    @PostMapping("/class/{classCode}/seed-defaults")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<List<SubjectResponse>> seedDefaults(@PathVariable String classCode) {
        return ApiResponse.ok("Default subjects seeded for Class " + classCode,
                subjectService.seedDefaultSubjectsForClass(classCode));
    }

    @GetMapping("/class/{classCode}")
    public ApiResponse<List<SubjectResponse>> listByClass(@PathVariable String classCode) {
        return ApiResponse.ok(subjectService.listByClass(classCode));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<SubjectResponse> update(@PathVariable Long id, @Valid @RequestBody SubjectRequest request) {
        return ApiResponse.ok("Subject updated", subjectService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        subjectService.delete(id);
        return ApiResponse.ok("Subject deleted", null);
    }
}
