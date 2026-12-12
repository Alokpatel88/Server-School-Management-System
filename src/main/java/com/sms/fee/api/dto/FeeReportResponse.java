package com.sms.fee.api.dto;

import java.math.BigDecimal;

public record FeeReportResponse(
        BigDecimal totalDue,
        BigDecimal totalCollected,
        BigDecimal totalPending
) {
}
