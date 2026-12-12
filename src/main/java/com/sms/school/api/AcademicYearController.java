package com.sms.school.api;

import com.sms.school.api.dto.AcademicYearResponse;
import com.sms.school.api.dto.CreateAcademicYearRequest;
import com.sms.school.service.AcademicYearService;
import com.sms.shared.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/academic-years")
@RequiredArgsConstructor
public class AcademicYearController {

    private final AcademicYearService academicYearService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'SUPER_ADMIN')")
    public ApiResponse<AcademicYearResponse> create(@Valid @RequestBody CreateAcademicYearRequest request) {
        return ApiResponse.ok("Academic year created", academicYearService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'SUPER_ADMIN')")
    public ApiResponse<AcademicYearResponse> update(@PathVariable Long id, @Valid @RequestBody CreateAcademicYearRequest request) {
        return ApiResponse.ok("Academic year updated", academicYearService.update(id, request));
    }

    @GetMapping
    public ApiResponse<List<AcademicYearResponse>> list() {
        return ApiResponse.ok(academicYearService.listAll());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        academicYearService.delete(id);
        return ApiResponse.ok("Academic year deleted", null);
    }
}
