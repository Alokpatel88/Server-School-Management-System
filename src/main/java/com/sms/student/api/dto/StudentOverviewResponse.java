package com.sms.student.api.dto;

import com.sms.school.NoticeSummary;

import java.math.BigDecimal;
import java.util.List;

public record StudentOverviewResponse(
        StudentResponse student,
        BigDecimal totalFeeDue,
        List<NoticeSummary> recentNotices
) {
}
