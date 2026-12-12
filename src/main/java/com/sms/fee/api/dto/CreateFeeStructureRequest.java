package com.sms.fee.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateFeeStructureRequest(
        @NotNull Long academicYearId,
        @NotBlank String classId,
        @NotBlank String feeType,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @NotBlank String frequency
) {
}
