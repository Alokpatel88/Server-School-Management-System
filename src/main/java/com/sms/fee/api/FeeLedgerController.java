package com.sms.fee.api;

import com.sms.fee.api.dto.FeeAdvancedDto.ApplyDiscountRequest;
import com.sms.fee.api.dto.FeeAdvancedDto.ApplyLateFeeRequest;
import com.sms.fee.api.dto.FeeLedgerResponse;
import com.sms.fee.service.FeeLedgerService;
import com.sms.shared.response.ApiResponse;
import com.sms.shared.response.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/fee-ledgers")
@RequiredArgsConstructor
public class FeeLedgerController {

    private final FeeLedgerService service;

    @GetMapping("/student/{studentId}")
    public ApiResponse<List<FeeLedgerResponse>> getByStudent(@PathVariable Long studentId) {
        return ApiResponse.ok(service.getByStudent(studentId));
    }

    @GetMapping
    public ApiResponse<PageResponse<FeeLedgerResponse>> listByStatus(
            @RequestParam(defaultValue = "PENDING") String status, Pageable pageable) {
        return ApiResponse.ok(service.listByStatus(status, pageable));
    }

    @PatchMapping("/{id}/discount")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ApiResponse<FeeLedgerResponse> applyDiscount(
            @PathVariable Long id,
            @Valid @RequestBody ApplyDiscountRequest request) {
        return ApiResponse.ok("Discount applied", service.applyDiscount(id, request.discountAmount(), request.reason()));
    }

    @PatchMapping("/{id}/late-fee")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ApiResponse<FeeLedgerResponse> applyLateFee(
            @PathVariable Long id,
            @Valid @RequestBody ApplyLateFeeRequest request) {
        return ApiResponse.ok("Late fee applied", service.applyLateFee(id, request.lateFeeAmount()));
    }
}
