package com.sms.fee.service;

import com.sms.fee.api.dto.PaymentResponse;
import com.sms.fee.api.dto.RecordPaymentRequest;
import com.sms.fee.domain.FeeLedger;
import com.sms.fee.domain.FeeLedgerRepository;
import com.sms.fee.domain.Payment;
import com.sms.fee.domain.PaymentRepository;
import com.sms.shared.exception.BusinessException;
import com.sms.shared.exception.ResourceNotFoundException;
import com.sms.shared.idempotency.IdempotencyService;
import com.sms.shared.response.PageResponse;
import com.sms.shared.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Handles payment collection with Idempotency-Key protection, @Version optimistic locking,
 * and immutable reversal entries (never edits financial amounts in place).
 * Uses TransactionTemplate inside IdempotencyService callback to avoid Spring self-invocation proxy bypass.
 */
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final FeeLedgerRepository ledgerRepository;
    private final FeeLedgerService feeLedgerService;
    private final IdempotencyService idempotencyService;
    private final TransactionTemplate transactionTemplate;

    public PaymentResponse recordPaymentIdempotent(String idempotencyKey, RecordPaymentRequest request) {
        String schoolCode = TenantContext.getCurrentTenant();
        return idempotencyService.execute(
                idempotencyKey,
                schoolCode,
                "POST:/api/v1/payments",
                request,
                PaymentResponse.class,
                () -> transactionTemplate.execute(status -> recordPaymentInternal(request))
        );
    }

    public PaymentResponse recordPaymentInternal(RecordPaymentRequest request) {
        FeeLedger ledger = ledgerRepository.findById(request.ledgerId())
                .orElseThrow(() -> new ResourceNotFoundException("FeeLedger", request.ledgerId()));

        if ("PAID".equals(ledger.getStatus())) {
            throw new BusinessException("FEE_ALREADY_PAID", "This fee ledger is already fully paid.", HttpStatus.CONFLICT);
        }

        BigDecimal remaining = ledger.getRemainingAmount();
        if (request.amount().compareTo(remaining) > 0) {
            throw new BusinessException("OVERPAYMENT_NOT_ALLOWED",
                    "Payment amount exceeds remaining due: " + remaining, HttpStatus.BAD_REQUEST);
        }

        BigDecimal newPaid = ledger.getPaidAmount().add(request.amount());
        ledger.setPaidAmount(newPaid);
        ledger.setStatus(newPaid.compareTo(ledger.getDueAmount()) >= 0 ? "PAID" : "PARTIAL");
        ledgerRepository.save(ledger);

        Payment saved = paymentRepository.save(Payment.builder()
                .ledgerId(ledger.getId())
                .studentId(ledger.getStudentId())
                .amount(request.amount())
                .paymentMode(request.paymentMode().trim().toUpperCase())
                .transactionRef(request.transactionRef())
                .reversal(false)
                .paidAt(Instant.now())
                .build());

        feeLedgerService.syncStudentFeeSummary(ledger.getStudentId());
        return PaymentResponse.from(saved);
    }

    @Transactional
    public PaymentResponse reversePayment(Long paymentId) {
        Payment original = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", paymentId));

        if (original.isReversal()) {
            throw new BusinessException("CANNOT_REVERSE_REVERSAL", "Cannot reverse a reversal entry.");
        }
        if (paymentRepository.existsByReversedPaymentId(paymentId)) {
            throw new BusinessException("ALREADY_REVERSED", "Payment has already been reversed.", HttpStatus.CONFLICT);
        }

        FeeLedger ledger = ledgerRepository.findById(original.getLedgerId())
                .orElseThrow(() -> new ResourceNotFoundException("FeeLedger", original.getLedgerId()));

        BigDecimal updatedPaid = ledger.getPaidAmount().subtract(original.getAmount()).max(BigDecimal.ZERO);
        ledger.setPaidAmount(updatedPaid);
        ledger.setStatus(updatedPaid.compareTo(BigDecimal.ZERO) == 0 ? "PENDING" : "PARTIAL");
        ledgerRepository.save(ledger);

        Payment reversal = paymentRepository.save(Payment.builder()
                .ledgerId(original.getLedgerId())
                .studentId(original.getStudentId())
                .amount(original.getAmount().negate())
                .paymentMode(original.getPaymentMode())
                .transactionRef("REV-" + original.getId())
                .reversal(true)
                .reversedPaymentId(original.getId())
                .paidAt(Instant.now())
                .build());

        feeLedgerService.syncStudentFeeSummary(ledger.getStudentId());
        return PaymentResponse.from(reversal);
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> getStudentPayments(Long studentId, Pageable pageable) {
        return PageResponse.from(paymentRepository.findByStudentIdOrderByPaidAtDesc(studentId, pageable)
                .map(PaymentResponse::from));
    }
}
