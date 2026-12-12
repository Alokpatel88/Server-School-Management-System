package com.sms.school;

import java.time.Instant;

public record SchoolOnboardedEvent(
        Long schoolId,
        String schoolCode,
        String schoolName,
        String adminEmail,
        Instant onboardedAt
) {
}
