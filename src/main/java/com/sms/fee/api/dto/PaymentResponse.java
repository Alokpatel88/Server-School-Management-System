package com.sms.fee.api.dto;

import com.sms.fee.domain.Payment;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        Long id,
        Long ledgerId,
        Long studentId,
        BigDecimal amount,
        String paymentMode,
        String transactionRef,
        boolean reversal,
        Long reversedPaymentId,
        Instant paidAt
) {
    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(p.getId(), p.getLedgerId(), p.getStudentId(),
                p.getAmount(), p.getPaymentMode(), p.getTransactionRef(),
                p.isReversal(), p.getReversedPaymentId(), p.getPaidAt());
    }
}
