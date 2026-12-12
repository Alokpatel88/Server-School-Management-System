package com.sms.school;

import java.time.Instant;

public record NoticeSummary(
        Long id,
        String title,
        String targetAudience,
        Instant publishedAt
) {
}
