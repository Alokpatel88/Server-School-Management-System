package com.sms.dashboard.api;

import com.sms.dashboard.api.dto.DashboardDto.DashboardAnalyticsResponse;
import com.sms.dashboard.service.DashboardAnalyticsService;
import com.sms.dashboard.service.ReportExportService;
import com.sms.shared.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class DashboardController {

    private static final MediaType XLSX_MEDIA_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final DashboardAnalyticsService analyticsService;
    private final ReportExportService exportService;

    @GetMapping("/dashboard/analytics")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT', 'TEACHER')")
    public ApiResponse<DashboardAnalyticsResponse> getAnalytics(
            @RequestParam(required = false) String classCode,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate) {
        return ApiResponse.ok(analyticsService.getAnalytics(classCode, fromDate, toDate));
    }

    @GetMapping("/reports/export/fees")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ResponseEntity<byte[]> exportFees(
            @RequestParam(defaultValue = "PDF") String format,
            @RequestParam(required = false) String classCode) {
        boolean isExcel = "EXCEL".equalsIgnoreCase(format);
        byte[] bytes = exportService.exportFeesReport(format, classCode);
        return ResponseEntity.ok()
                .contentType(isExcel ? XLSX_MEDIA_TYPE : MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"fee-report." + (isExcel ? "xlsx" : "pdf") + "\"")
                .body(bytes);
    }

    @GetMapping("/reports/export/attendance")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'TEACHER')")
    public ResponseEntity<byte[]> exportAttendance(
            @RequestParam(defaultValue = "PDF") String format,
            @RequestParam(required = false) String classCode,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate) {
        boolean isExcel = "EXCEL".equalsIgnoreCase(format);
        byte[] bytes = exportService.exportAttendanceReport(format, classCode, fromDate, toDate);
        return ResponseEntity.ok()
                .contentType(isExcel ? XLSX_MEDIA_TYPE : MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"attendance-report." + (isExcel ? "xlsx" : "pdf") + "\"")
                .body(bytes);
    }
}
