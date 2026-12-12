package com.sms.student.service;

import com.sms.shared.exception.BusinessException;
import com.sms.shared.exception.ResourceNotFoundException;
import com.sms.shared.tenant.TenantContext;
import com.sms.student.AttendanceInternalApi;
import com.sms.student.SessionAttendanceSummary;
import com.sms.student.StudentAbsentEvent;
import com.sms.student.api.dto.AttendanceDto.*;
import com.sms.student.domain.Student;
import com.sms.student.domain.StudentAttendance;
import com.sms.student.domain.StudentAttendanceRepository;
import com.sms.student.domain.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AttendanceService implements AttendanceInternalApi {

    private static final Set<String> VALID_STATUSES = Set.of("PRESENT", "ABSENT", "LATE", "LEAVE");

    private final StudentAttendanceRepository repository;
    private final StudentRepository studentRepository;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * Upserts daily or session-wise attendance for an entire class.
     * Publishes StudentAbsentEvent whenever a student transitions to ABSENT.
     */
    @Transactional
    public List<AttendanceResponse> markBulk(BulkAttendanceRequest req) {
        List<AttendanceResponse> results = new ArrayList<>();
        String schoolCode = TenantContext.getCurrentTenant();

        for (StudentMarkItem item : req.records()) {
            String normalizedStatus = normalizeStatus(item.status());

            Optional<StudentAttendance> existingOpt = (req.sessionId() != null)
                    ? repository.findByStudentIdAndSessionId(item.studentId(), req.sessionId())
                    : repository.findByStudentIdAndAttendanceDate(item.studentId(), req.attendanceDate());

            String previousStatus = existingOpt.map(StudentAttendance::getStatus).orElse(null);

            StudentAttendance entity = existingOpt.orElseGet(() -> StudentAttendance.builder()
                    .studentId(item.studentId())
                    .sessionId(req.sessionId())
                    .classCode(req.classCode().trim())
                    .section(req.section())
                    .attendanceDate(req.attendanceDate())
                    .build());

            entity.setStatus(normalizedStatus);
            entity.setRemarks(item.remarks());
            StudentAttendance saved = repository.save(entity);

            if ("ABSENT".equals(normalizedStatus) && !"ABSENT".equalsIgnoreCase(previousStatus)) {
                eventPublisher.publishEvent(new StudentAbsentEvent(
                        schoolCode, saved.getId(), saved.getStudentId(),
                        saved.getClassCode(), saved.getSessionId(),
                        saved.getAttendanceDate(), Instant.now()
                ));
            }
            results.add(AttendanceResponse.from(saved));
        }
        return results;
    }

    @Transactional
    public AttendanceResponse update(Long id, String status, String remarks) {
        StudentAttendance a = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("StudentAttendance", id));
        String normalizedStatus = normalizeStatus(status);
        String previousStatus = a.getStatus();

        a.setStatus(normalizedStatus);
        a.setRemarks(remarks);
        StudentAttendance saved = repository.save(a);

        if ("ABSENT".equals(normalizedStatus) && !"ABSENT".equalsIgnoreCase(previousStatus)) {
            eventPublisher.publishEvent(new StudentAbsentEvent(
                    TenantContext.getCurrentTenant(), saved.getId(), saved.getStudentId(),
                    saved.getClassCode(), saved.getSessionId(),
                    saved.getAttendanceDate(), Instant.now()
            ));
        }
        return AttendanceResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> getClassAttendance(String classCode, LocalDate date) {
        return repository.findByClassCodeIgnoreCaseAndAttendanceDateOrderByStudentIdAsc(classCode.trim(), date)
                .stream().map(AttendanceResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public AttendanceSummaryResponse getStudentSummary(Long studentId, LocalDate from, LocalDate to) {
        LocalDate start = from != null ? from : LocalDate.now().withDayOfYear(1);
        LocalDate end = to != null ? to : LocalDate.now();
        List<StudentAttendance> list = repository
                .findByStudentIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(studentId, start, end);
        return buildSummary(studentId, start, end, list);
    }

    @Transactional(readOnly = true)
    public ClassMonthlyAttendanceReport getClassMonthlyReport(
            String classCode, int month, int year, double threshold) {
        YearMonth ym = YearMonth.of(year, month);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        List<Student> students = studentRepository
                .findByClassIdIgnoreCaseAndStatusOrderByRollNumberAscFirstNameAsc(classCode.trim(), "ACTIVE");
        List<StudentAttendance> records = repository
                .findByClassCodeIgnoreCaseAndAttendanceDateBetweenOrderByAttendanceDateAsc(classCode.trim(), start, end);

        Map<Long, List<StudentAttendance>> byStudent = records.stream()
                .collect(Collectors.groupingBy(StudentAttendance::getStudentId));

        List<StudentMonthlyRow> rows = new ArrayList<>();
        double sumPct = 0.0;
        int lowCount = 0;

        for (Student st : students) {
            List<StudentAttendance> stRecs = byStudent.getOrDefault(st.getId(), List.of());
            AttendanceSummaryResponse sum = buildSummary(st.getId(), start, end, stRecs);
            boolean low = sum.totalDays() > 0 && sum.attendancePercentage() < threshold;
            if (low) lowCount++;
            sumPct += sum.attendancePercentage();
            rows.add(new StudentMonthlyRow(
                    st.getId(), st.getAdmissionNo(), st.getFullName(),
                    sum.totalDays(), sum.presentDays(), sum.absentDays(),
                    sum.lateDays(), sum.leaveDays(), sum.attendancePercentage(), low
            ));
        }

        double avg = rows.isEmpty() ? 0.0 : Math.round((sumPct / rows.size()) * 100.0) / 100.0;
        return new ClassMonthlyAttendanceReport(classCode.trim(), month, year, threshold, avg, lowCount, rows);
    }

    @Transactional(readOnly = true)
    public List<LowAttendanceAlertResponse> getLowAttendanceAlerts(
            double threshold, LocalDate from, LocalDate to) {
        LocalDate start = from != null ? from : LocalDate.now().withDayOfMonth(1);
        LocalDate end = to != null ? to : LocalDate.now();

        List<StudentAttendance> all = repository.findByAttendanceDateBetween(start, end);
        Map<Long, List<StudentAttendance>> byStudent = all.stream()
                .collect(Collectors.groupingBy(StudentAttendance::getStudentId));

        Map<Long, Student> studentMap = studentRepository.findAllById(byStudent.keySet())
                .stream().collect(Collectors.toMap(Student::getId, Function.identity()));

        List<LowAttendanceAlertResponse> alerts = new ArrayList<>();
        for (Map.Entry<Long, List<StudentAttendance>> entry : byStudent.entrySet()) {
            Student st = studentMap.get(entry.getKey());
            if (st == null || !"ACTIVE".equalsIgnoreCase(st.getStatus())) continue;
            AttendanceSummaryResponse sum = buildSummary(st.getId(), start, end, entry.getValue());
            if (sum.totalDays() > 0 && sum.attendancePercentage() < threshold) {
                alerts.add(new LowAttendanceAlertResponse(
                        st.getId(), st.getAdmissionNo(), st.getFullName(),
                        st.getClassId(), st.getSection(),
                        sum.totalDays(), sum.presentDays(), sum.attendancePercentage(), threshold
                ));
            }
        }
        alerts.sort(Comparator.comparingDouble(LowAttendanceAlertResponse::attendancePercentage));
        return alerts;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SessionAttendanceSummary> getAttendanceBySession(Long sessionId) {
        return repository.findBySessionIdOrderByStudentIdAsc(sessionId).stream()
                .map(a -> new SessionAttendanceSummary(
                        a.getId(), a.getStudentId(), a.getSessionId(),
                        a.getClassCode(), a.getSection(), a.getAttendanceDate(),
                        a.getStatus(), a.getRemarks()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasAttendanceForSession(Long sessionId) {
        return repository.existsBySessionId(sessionId);
    }

    private AttendanceSummaryResponse buildSummary(
            Long studentId, LocalDate start, LocalDate end, List<StudentAttendance> list) {
        long total = list.size();
        long present = list.stream().filter(a -> "PRESENT".equalsIgnoreCase(a.getStatus()) || "LATE".equalsIgnoreCase(a.getStatus())).count();
        long absent = list.stream().filter(a -> "ABSENT".equalsIgnoreCase(a.getStatus())).count();
        long late = list.stream().filter(a -> "LATE".equalsIgnoreCase(a.getStatus())).count();
        long leave = list.stream().filter(a -> "LEAVE".equalsIgnoreCase(a.getStatus())).count();
        double pct = total == 0 ? 0.0 : Math.round((present * 10000.0) / total) / 100.0;
        return new AttendanceSummaryResponse(studentId, start, end, total, present, absent, late, leave, pct);
    }

    private String normalizeStatus(String status) {
        String norm = status != null ? status.trim().toUpperCase() : "";
        if (!VALID_STATUSES.contains(norm)) {
            throw new BusinessException("INVALID_ATTENDANCE_STATUS",
                    "Status must be PRESENT, ABSENT, LATE, or LEAVE", HttpStatus.BAD_REQUEST);
        }
        return norm;
    }
}
