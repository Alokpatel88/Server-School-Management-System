package com.sms.student;

import java.math.BigDecimal;

public record StudentSummary(
        Long id,
        String admissionNo,
        String fullName,
        String classId,
        String section,
        BigDecimal totalFeeDue,
        String status
) {
}
