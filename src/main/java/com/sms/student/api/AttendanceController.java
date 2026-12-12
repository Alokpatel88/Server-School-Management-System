package com.sms.student.api;

import com.sms.shared.response.ApiResponse;
import com.sms.student.api.dto.AttendanceDto.*;
import com.sms.student.service.AttendanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @PostMapping("/bulk")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<List<AttendanceResponse>> markBulk(@Valid @RequestBody BulkAttendanceRequest request) {
        return ApiResponse.ok("Attendance saved", attendanceService.markBulk(request));
    }

    @PostMapping("/session/{sessionId}/bulk")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<List<AttendanceResponse>> markSessionBulk(
            @PathVariable Long sessionId,
            @Valid @RequestBody BulkAttendanceRequest request) {
        BulkAttendanceRequest withSession = new BulkAttendanceRequest(
                request.classCode(), request.section(), request.attendanceDate(), sessionId, request.records()
        );
        return ApiResponse.ok("Session attendance saved", attendanceService.markBulk(withSession));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<AttendanceResponse> update(
            @PathVariable Long id,
            @RequestParam String status,
            @RequestParam(required = false) String remarks) {
        return ApiResponse.ok("Attendance updated", attendanceService.update(id, status, remarks));
    }

    @GetMapping("/class/{classCode}")
    public ApiResponse<List<AttendanceResponse>> getClassAttendance(
            @PathVariable String classCode,
            @RequestParam LocalDate date) {
        return ApiResponse.ok(attendanceService.getClassAttendance(classCode, date));
    }

    @GetMapping("/student/{studentId}/summary")
    public ApiResponse<AttendanceSummaryResponse> getStudentSummary(
            @PathVariable Long studentId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return ApiResponse.ok(attendanceService.getStudentSummary(studentId, from, to));
    }

    @GetMapping("/reports/class/{classCode}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<ClassMonthlyAttendanceReport> getClassMonthlyReport(
            @PathVariable String classCode,
            @RequestParam int month,
            @RequestParam int year,
            @RequestParam(defaultValue = "75.0") double threshold) {
        return ApiResponse.ok(attendanceService.getClassMonthlyReport(classCode, month, year, threshold));
    }

    @GetMapping("/alerts")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ApiResponse<List<LowAttendanceAlertResponse>> getLowAttendanceAlerts(
            @RequestParam(defaultValue = "75.0") double threshold,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return ApiResponse.ok(attendanceService.getLowAttendanceAlerts(threshold, from, to));
    }
}
