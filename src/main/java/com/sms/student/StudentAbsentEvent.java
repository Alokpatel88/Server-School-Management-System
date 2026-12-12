package com.sms.student;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Published via Spring Modulith whenever a student is marked ABSENT.
 * Consumed asynchronously by the notification module to alert parents
 * with deterministic deduplication on attendanceId.
 */
public record StudentAbsentEvent(
        String schoolCode,
        Long attendanceId,
        Long studentId,
        String classCode,
        Long sessionId,
        LocalDate attendanceDate,
        Instant recordedAt
) {}
