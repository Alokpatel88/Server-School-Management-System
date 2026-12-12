package com.sms.student;

import java.math.BigDecimal;

public record FeeSummaryRequest(
        BigDecimal totalFeeDue
) {
}
