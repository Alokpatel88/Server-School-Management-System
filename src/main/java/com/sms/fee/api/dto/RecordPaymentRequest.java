package com.sms.fee.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record RecordPaymentRequest(
        @NotNull Long ledgerId,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @NotBlank String paymentMode,
        String transactionRef
) {
}
