package com.sms.fee.api;

import com.sms.fee.api.dto.FeeAdvancedDto.DefaulterRow;
import com.sms.fee.api.dto.FeeAdvancedDto.MonthlyCollectionReport;
import com.sms.fee.api.dto.FeeReportResponse;
import com.sms.fee.service.FeeReportService;
import com.sms.shared.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/fee-reports")
@RequiredArgsConstructor
public class FeeReportController {

    private final FeeReportService reportService;

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ApiResponse<FeeReportResponse> getSummary() {
        return ApiResponse.ok(reportService.getSummaryReport());
    }

    @GetMapping("/defaulters")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ApiResponse<List<DefaulterRow>> getDefaulters() {
        return ApiResponse.ok(reportService.getDefaulters());
    }

    @GetMapping("/monthly")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ApiResponse<MonthlyCollectionReport> getMonthly(@RequestParam(required = false) Integer year) {
        int y = year != null ? year : LocalDate.now().getYear();
        return ApiResponse.ok(reportService.getMonthlyCollectionReport(y));
    }
}
