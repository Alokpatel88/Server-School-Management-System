package com.sms.fee.api.dto;

import com.sms.fee.domain.FeeStructure;

import java.math.BigDecimal;

public record FeeStructureResponse(
        Long id,
        Long academicYearId,
        String classId,
        String feeType,
        BigDecimal amount,
        String frequency
) {
    public static FeeStructureResponse from(FeeStructure fs) {
        return new FeeStructureResponse(fs.getId(), fs.getAcademicYearId(), fs.getClassId(),
                fs.getFeeType(), fs.getAmount(), fs.getFrequency());
    }
}
