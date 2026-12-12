package com.sms.dashboard.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class DashboardDto {
    private DashboardDto() {}

    public record RecentTransactionRow(
            Long paymentId,
            Long studentId,
            BigDecimal amount,
            String paymentMode,
            String transactionRef,
            String paidAt
    ) {}

    public record RecentNotificationRow(
            Long id,
            String channel,
            String notificationType,
            String recipient,
            String status,
            String createdAt
    ) {}

    public record AttendanceTrendPoint(
            String month,
            long presentCount,
            long absentCount,
            double attendancePercentage
    ) {}

    public record DashboardAlert(
            String severity, // WARNING, CRITICAL, INFO
            String category, // FEES, ATTENDANCE, NOTIFICATIONS
            String message
    ) {}

    public record DashboardAnalyticsResponse(
            long totalStudents,
            long activeStudents,
            long totalTeachers,
            long totalClasses,
            long sessionsToday,
            long todayPresent,
            long todayAbsent,
            BigDecimal totalFeeDue,
            BigDecimal totalFeeCollected,
            BigDecimal totalFeePending,
            long overdueLedgersCount,
            List<RecentTransactionRow> recentTransactions,
            List<RecentNotificationRow> recentNotifications,
            List<AttendanceTrendPoint> monthlyAttendanceTrend,
            List<DashboardAlert> alerts,
            LocalDate fromDate,
            LocalDate toDate,
            String classCodeFilter
    ) {}
}
