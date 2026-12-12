package com.sms.student.api.dto;

import com.sms.student.domain.StudentAttendance;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

public final class AttendanceDto {
    private AttendanceDto() {}

    public record BulkAttendanceRequest(
            @NotBlank String classCode,
            String section,
            @NotNull LocalDate attendanceDate,
            Long sessionId,
            @NotEmpty @Valid List<StudentMarkItem> records
    ) {}

    public record StudentMarkItem(
            @NotNull Long studentId,
            @NotBlank String status, // PRESENT, ABSENT, LATE, LEAVE
            String remarks
    ) {}

    public record AttendanceResponse(
            Long id,
            Long studentId,
            Long sessionId,
            String classCode,
            String section,
            LocalDate attendanceDate,
            String status,
            String remarks
    ) {
        public static AttendanceResponse from(StudentAttendance a) {
            return new AttendanceResponse(
                    a.getId(), a.getStudentId(), a.getSessionId(), a.getClassCode(),
                    a.getSection(), a.getAttendanceDate(), a.getStatus(), a.getRemarks()
            );
        }
    }

    public record AttendanceSummaryResponse(
            Long studentId,
            LocalDate fromDate,
            LocalDate toDate,
            long totalDays,
            long presentDays,
            long absentDays,
            long lateDays,
            long leaveDays,
            double attendancePercentage
    ) {}

    public record StudentMonthlyRow(
            Long studentId,
            String admissionNo,
            String studentName,
            long totalDays,
            long presentDays,
            long absentDays,
            long lateDays,
            long leaveDays,
            double attendancePercentage,
            boolean lowAttendanceAlert
    ) {}

    public record ClassMonthlyAttendanceReport(
            String classCode,
            int month,
            int year,
            double thresholdPercentage,
            double classAveragePercentage,
            int lowAttendanceCount,
            List<StudentMonthlyRow> students
    ) {}

    public record LowAttendanceAlertResponse(
            Long studentId,
            String admissionNo,
            String studentName,
            String classCode,
            String section,
            long totalDays,
            long presentDays,
            double attendancePercentage,
            double thresholdPercentage
    ) {}
}
