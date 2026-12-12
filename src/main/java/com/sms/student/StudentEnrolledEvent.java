package com.sms.student;

import java.time.Instant;

public record StudentEnrolledEvent(
        String schoolCode,
        Long studentId,
        String classId,
        Long academicYearId,
        Instant enrolledAt
) {
}
