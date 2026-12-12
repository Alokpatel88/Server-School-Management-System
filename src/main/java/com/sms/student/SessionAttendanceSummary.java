package com.sms.student;

import java.time.LocalDate;

public record SessionAttendanceSummary(
        Long id,
        Long studentId,
        Long sessionId,
        String classCode,
        String section,
        LocalDate attendanceDate,
        String status,
        String remarks
) {}
