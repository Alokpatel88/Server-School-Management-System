package com.sms.fee.api.dto;

import com.sms.fee.domain.FeeLedger;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FeeLedgerResponse(
        Long id,
        Long studentId,
        Long feeStructureId,
        BigDecimal dueAmount,
        BigDecimal discountAmount,
        BigDecimal lateFeeAmount,
        BigDecimal netDueAmount,
        BigDecimal paidAmount,
        BigDecimal remainingAmount,
        int installmentNo,
        String discountReason,
        String status,
        LocalDate dueDate
) {
    public static FeeLedgerResponse from(FeeLedger l) {
        return new FeeLedgerResponse(
                l.getId(), l.getStudentId(), l.getFeeStructureId(),
                l.getDueAmount(), l.getDiscountAmount(), l.getLateFeeAmount(),
                l.getNetDueAmount(), l.getPaidAmount(), l.getRemainingAmount(),
                l.getInstallmentNo(), l.getDiscountReason(), l.getStatus(), l.getDueDate()
        );
    }
}
