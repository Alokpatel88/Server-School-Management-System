package com.sms.fee.api.dto;

import com.sms.fee.domain.FeeReminderRule;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class FeeAdvancedDto {
    private FeeAdvancedDto() {}

    public record ApplyDiscountRequest(
            @NotNull @DecimalMin("0.00") BigDecimal discountAmount,
            @NotBlank String reason
    ) {}

    public record ApplyLateFeeRequest(
            @NotNull @DecimalMin("0.00") BigDecimal lateFeeAmount
    ) {}

    public record ReminderRuleRequest(
            @NotBlank String ruleCode,
            int offsetDays,
            @NotBlank String channel,
            Boolean active
    ) {}

    public record ReminderRuleResponse(
            Long id,
            String ruleCode,
            int offsetDays,
            String channel,
            boolean active
    ) {
        public static ReminderRuleResponse from(FeeReminderRule r) {
            return new ReminderRuleResponse(r.getId(), r.getRuleCode(), r.getOffsetDays(), r.getChannel(), r.isActive());
        }
    }

    public record DefaulterRow(
            Long ledgerId,
            Long studentId,
            String admissionNo,
            String studentName,
            String classCode,
            BigDecimal netDueAmount,
            BigDecimal paidAmount,
            BigDecimal remainingAmount,
            LocalDate dueDate,
            String status
    ) {}

    public record MonthlyCollectionPoint(
            int month,
            BigDecimal collectedAmount,
            int transactionCount
    ) {}

    public record MonthlyCollectionReport(
            int year,
            BigDecimal yearlyTotalCollected,
            List<MonthlyCollectionPoint> months
    ) {}
}
