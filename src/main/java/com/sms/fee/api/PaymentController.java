package com.sms.fee.api;

import com.sms.fee.api.dto.PaymentResponse;
import com.sms.fee.api.dto.RecordPaymentRequest;
import com.sms.fee.service.PaymentReceiptService;
import com.sms.fee.service.PaymentService;
import com.sms.shared.response.ApiResponse;
import com.sms.shared.response.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentReceiptService receiptService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT', 'PARENT')")
    public ApiResponse<PaymentResponse> recordPayment(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody RecordPaymentRequest request) {
        return ApiResponse.ok("Payment recorded", paymentService.recordPaymentIdempotent(idempotencyKey, request));
    }

    @PostMapping("/{id}/reverse")
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN', 'PRINCIPAL', 'ACCOUNTANT')")
    public ApiResponse<PaymentResponse> reversePayment(@PathVariable Long id) {
        return ApiResponse.ok("Payment reversed", paymentService.reversePayment(id));
    }

    @GetMapping("/student/{studentId}")
    public ApiResponse<PageResponse<PaymentResponse>> getByStudent(
            @PathVariable Long studentId, Pageable pageable) {
        return ApiResponse.ok(paymentService.getStudentPayments(studentId, pageable));
    }

    @GetMapping(value = "/{id}/receipt", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> downloadReceipt(@PathVariable Long id) {
        byte[] pdf = receiptService.generateReceiptPdf(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"receipt-" + id + ".pdf\"")
                .body(pdf);
    }
}
