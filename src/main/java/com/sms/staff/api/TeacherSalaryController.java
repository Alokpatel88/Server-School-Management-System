package com.sms.staff.api;

import com.sms.shared.response.ApiResponse;
import com.sms.staff.api.dto.StaffDto.*;
import com.sms.staff.service.TeacherSalaryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/salaries")
@RequiredArgsConstructor
public class TeacherSalaryController {

    private final TeacherSalaryService salaryService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ApiResponse<SalaryResponse> create(@Valid @RequestBody UpsertSalaryRequest request) {
        return ApiResponse.ok("Salary record created", salaryService.create(request));
    }

    @PostMapping("/generate")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ApiResponse<List<SalaryResponse>> generateMonthly(
            @RequestParam int month,
            @RequestParam int year) {
        return ApiResponse.ok("Monthly payroll generated", salaryService.generateMonthlyPayroll(month, year));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ApiResponse<SalaryResponse> update(@PathVariable Long id, @Valid @RequestBody UpsertSalaryRequest request) {
        return ApiResponse.ok("Salary updated", salaryService.update(id, request));
    }

    @PatchMapping("/{id}/pay")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ApiResponse<SalaryResponse> markPaid(@PathVariable Long id, @Valid @RequestBody MarkSalaryPaidRequest request) {
        return ApiResponse.ok("Salary marked as PAID", salaryService.markPaid(id, request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ApiResponse<List<SalaryResponse>> listByPeriod(@RequestParam int month, @RequestParam int year) {
        return ApiResponse.ok(salaryService.listByPeriod(month, year));
    }

    @GetMapping("/teacher/{teacherId}")
    public ApiResponse<List<SalaryResponse>> listByTeacher(@PathVariable Long teacherId) {
        return ApiResponse.ok(salaryService.listByTeacher(teacherId));
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ApiResponse<PayrollSummaryResponse> summary(@RequestParam int month, @RequestParam int year) {
        return ApiResponse.ok(salaryService.getSummary(month, year));
    }
}
