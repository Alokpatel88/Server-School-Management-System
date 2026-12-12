package com.sms.fee.api;

import com.sms.fee.api.dto.CreateFeeStructureRequest;
import com.sms.fee.api.dto.FeeStructureResponse;
import com.sms.fee.service.FeeStructureService;
import com.sms.shared.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/fee-structures")
@RequiredArgsConstructor
public class FeeStructureController {

    private final FeeStructureService service;

    @PostMapping
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ApiResponse<FeeStructureResponse> create(@Valid @RequestBody CreateFeeStructureRequest request) {
        return ApiResponse.ok("Fee structure created", service.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ApiResponse<FeeStructureResponse> update(@PathVariable Long id, @Valid @RequestBody CreateFeeStructureRequest request) {
        return ApiResponse.ok("Fee structure updated", service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.ok("Fee structure deleted", null);
    }

    @GetMapping
    public ApiResponse<List<FeeStructureResponse>> list(@RequestParam(required = false) String classId) {
        return ApiResponse.ok(service.listByClass(classId));
    }
}
