package com.sms.dashboard.service;

import com.sms.dashboard.api.dto.DashboardDto.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Executive Dashboard Aggregation Service.
 * Uses JPA EntityManager inside @Transactional(readOnly = true) so every query
 * automatically runs inside the authenticated tenant schema (tenant_<schoolCode>)
 * managed by SchemaMultiTenantConnectionProvider.
 */
@Service
public class DashboardAnalyticsService {

    @PersistenceContext
    private EntityManager em;

    @Transactional(readOnly = true)
    public DashboardAnalyticsResponse getAnalytics(String classCode, LocalDate fromDate, LocalDate toDate) {
        LocalDate today = LocalDate.now();
        LocalDate start = fromDate != null ? fromDate : today.minusMonths(5).withDayOfMonth(1);
        LocalDate end = toDate != null ? toDate : today;
        String cls = (classCode != null && !classCode.isBlank()) ? classCode.trim() : null;

        long totalStudents = countScalar(
                cls == null
                        ? "SELECT COUNT(*) FROM students WHERE deleted = FALSE"
                        : "SELECT COUNT(*) FROM students WHERE deleted = FALSE AND LOWER(class_id) = LOWER(:cls)",
                cls);
        long activeStudents = countScalar(
                cls == null
                        ? "SELECT COUNT(*) FROM students WHERE deleted = FALSE AND status = 'ACTIVE'"
                        : "SELECT COUNT(*) FROM students WHERE deleted = FALSE AND status = 'ACTIVE' AND LOWER(class_id) = LOWER(:cls)",
                cls);
        long totalTeachers = countScalar("SELECT COUNT(*) FROM teachers WHERE deleted = FALSE AND status = 'ACTIVE'", null);
        long totalClasses = countScalar("SELECT COUNT(*) FROM school_classes WHERE deleted = FALSE AND active = TRUE", null);
        long sessionsToday = countScalarWithDate(
                "SELECT COUNT(*) FROM class_sessions WHERE deleted = FALSE AND session_date = :dt AND status <> 'CANCELLED'",
                today);

        long todayPresent = countScalarWithDate(
                "SELECT COUNT(*) FROM student_attendance WHERE deleted = FALSE AND attendance_date = :dt AND status IN ('PRESENT', 'LATE')",
                today);
        long todayAbsent = countScalarWithDate(
                "SELECT COUNT(*) FROM student_attendance WHERE deleted = FALSE AND attendance_date = :dt AND status = 'ABSENT'",
                today);

        BigDecimal totalFeeDue = decimalScalar(
                "SELECT COALESCE(SUM(due_amount - discount_amount + late_fee_amount), 0) FROM fee_ledgers WHERE deleted = FALSE");
        BigDecimal totalFeeCollected = decimalScalar(
                "SELECT COALESCE(SUM(paid_amount), 0) FROM fee_ledgers WHERE deleted = FALSE");
        BigDecimal totalFeePending = totalFeeDue.subtract(totalFeeCollected).max(BigDecimal.ZERO);
        long overdueLedgers = countScalar(
                "SELECT COUNT(*) FROM fee_ledgers WHERE deleted = FALSE AND status = 'OVERDUE'", null);

        List<RecentTransactionRow> recentTx = fetchRecentTransactions();
        List<RecentNotificationRow> recentNotifs = fetchRecentNotifications();
        List<AttendanceTrendPoint> trend = fetchMonthlyAttendanceTrend(start, end);
        List<DashboardAlert> alerts = buildAlerts(overdueLedgers, todayAbsent, totalFeePending);

        return new DashboardAnalyticsResponse(
                totalStudents, activeStudents, totalTeachers, totalClasses, sessionsToday,
                todayPresent, todayAbsent, totalFeeDue, totalFeeCollected, totalFeePending,
                overdueLedgers, recentTx, recentNotifs, trend, alerts, start, end, cls
        );
    }

    @SuppressWarnings("unchecked")
    private List<RecentTransactionRow> fetchRecentTransactions() {
        List<Object[]> rows = em.createNativeQuery(
                "SELECT id, student_id, amount, payment_mode, COALESCE(transaction_ref, 'N/A'), CAST(paid_at AS TEXT) " +
                "FROM payments WHERE deleted = FALSE ORDER BY paid_at DESC LIMIT 8"
        ).getResultList();
        return rows.stream().map(r -> new RecentTransactionRow(
                ((Number) r[0]).longValue(),
                ((Number) r[1]).longValue(),
                new BigDecimal(r[2].toString()),
                r[3].toString(),
                r[4].toString(),
                r[5].toString()
        )).toList();
    }

    @SuppressWarnings("unchecked")
    private List<RecentNotificationRow> fetchRecentNotifications() {
        List<Object[]> rows = em.createNativeQuery(
                "SELECT id, channel, notification_type, recipient, status, CAST(created_at AS TEXT) " +
                "FROM notification_logs WHERE deleted = FALSE ORDER BY created_at DESC LIMIT 8"
        ).getResultList();
        return rows.stream().map(r -> new RecentNotificationRow(
                ((Number) r[0]).longValue(),
                r[1].toString(),
                r[2].toString(),
                r[3].toString(),
                r[4].toString(),
                r[5].toString()
        )).toList();
    }

    @SuppressWarnings("unchecked")
    private List<AttendanceTrendPoint> fetchMonthlyAttendanceTrend(LocalDate from, LocalDate to) {
        List<Object[]> rows = em.createNativeQuery(
                "SELECT TO_CHAR(attendance_date, 'YYYY-MM') AS ym, " +
                "SUM(CASE WHEN status IN ('PRESENT', 'LATE') THEN 1 ELSE 0 END) AS pres, " +
                "SUM(CASE WHEN status = 'ABSENT' THEN 1 ELSE 0 END) AS abs " +
                "FROM student_attendance WHERE deleted = FALSE AND attendance_date BETWEEN :from AND :to " +
                "GROUP BY ym ORDER BY ym ASC"
        ).setParameter("from", from).setParameter("to", to).getResultList();

        List<AttendanceTrendPoint> points = new ArrayList<>();
        for (Object[] r : rows) {
            long pres = ((Number) r[1]).longValue();
            long abs = ((Number) r[2]).longValue();
            long total = pres + abs;
            double pct = total == 0 ? 0.0 : Math.round((pres * 10000.0) / total) / 100.0;
            points.add(new AttendanceTrendPoint(r[0].toString(), pres, abs, pct));
        }
        return points;
    }

    private List<DashboardAlert> buildAlerts(long overdueLedgers, long todayAbsent, BigDecimal pendingFees) {
        List<DashboardAlert> alerts = new ArrayList<>();
        if (overdueLedgers > 0) {
            alerts.add(new DashboardAlert("CRITICAL", "FEES",
                    overdueLedgers + " overdue fee ledger(s) require immediate follow-up."));
        }
        if (todayAbsent > 0) {
            alerts.add(new DashboardAlert("WARNING", "ATTENDANCE",
                    todayAbsent + " student(s) marked ABSENT today."));
        }
        if (pendingFees.compareTo(BigDecimal.ZERO) > 0) {
            alerts.add(new DashboardAlert("INFO", "FEES",
                    "Total pending fee balance across school: INR " + pendingFees.toPlainString()));
        }
        return alerts;
    }

    private long countScalar(String sql, String cls) {
        var q = em.createNativeQuery(sql);
        if (cls != null) q.setParameter("cls", cls);
        return ((Number) q.getSingleResult()).longValue();
    }

    private long countScalarWithDate(String sql, LocalDate dt) {
        return ((Number) em.createNativeQuery(sql).setParameter("dt", dt).getSingleResult()).longValue();
    }

    private BigDecimal decimalScalar(String sql) {
        Object res = em.createNativeQuery(sql).getSingleResult();
        return res == null ? BigDecimal.ZERO : new BigDecimal(res.toString());
    }
}
