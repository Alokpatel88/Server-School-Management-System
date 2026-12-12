package com.sms.student;

import com.sms.shared.tenant.TenantContext;
import com.sms.student.api.dto.AttendanceDto.*;
import com.sms.student.domain.Student;
import com.sms.student.domain.StudentAttendance;
import com.sms.student.domain.StudentAttendanceRepository;
import com.sms.student.domain.StudentRepository;
import com.sms.student.service.AttendanceService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    @Mock private StudentAttendanceRepository repository;
    @Mock private StudentRepository studentRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    @InjectMocks private AttendanceService attendanceService;

    @AfterEach
    void cleanup() {
        TenantContext.clear();
    }

    @Test
    void publishesAbsentEventOnlyForNewlyAbsentStudents() {
        TenantContext.setTenant("dps_noida");
        LocalDate today = LocalDate.of(2026, 12, 11);

        when(repository.findByStudentIdAndAttendanceDate(1L, today)).thenReturn(Optional.empty());
        when(repository.findByStudentIdAndAttendanceDate(2L, today)).thenReturn(Optional.empty());
        when(repository.save(any(StudentAttendance.class))).thenAnswer(inv -> {
            StudentAttendance a = inv.getArgument(0);
            a.setId(a.getStudentId() * 100);
            return a;
        });

        BulkAttendanceRequest req = new BulkAttendanceRequest("10", "A", today, null, List.of(
                new StudentMarkItem(1L, "PRESENT", null),
                new StudentMarkItem(2L, "ABSENT", "Sick")
        ));

        List<AttendanceResponse> res = attendanceService.markBulk(req);

        assertThat(res).hasSize(2);
        verify(eventPublisher, times(1)).publishEvent(any(StudentAbsentEvent.class));
    }

    @Test
    void doesNotDuplicateAbsentEventWhenAlreadyAbsent() {
        TenantContext.setTenant("dps_noida");
        LocalDate today = LocalDate.of(2026, 12, 11);
        StudentAttendance existing = StudentAttendance.builder()
                .id(200L).studentId(2L).classCode("10").attendanceDate(today).status("ABSENT").build();

        when(repository.findByStudentIdAndAttendanceDate(2L, today)).thenReturn(Optional.of(existing));
        when(repository.save(any(StudentAttendance.class))).thenReturn(existing);

        attendanceService.markBulk(new BulkAttendanceRequest("10", "A", today, null, List.of(
                new StudentMarkItem(2L, "ABSENT", "Updated remark")
        )));

        verify(eventPublisher, never()).publishEvent(any(StudentAbsentEvent.class));
    }

    @Test
    void flagsStudentsBelowAttendanceThreshold() {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 10);
        Student s1 = Student.builder().id(1L).admissionNo("ADM-1").firstName("Aarav").classId("10").status("ACTIVE").build();

        when(repository.findByAttendanceDateBetween(from, to)).thenReturn(List.of(
                StudentAttendance.builder().studentId(1L).status("PRESENT").build(),
                StudentAttendance.builder().studentId(1L).status("ABSENT").build(),
                StudentAttendance.builder().studentId(1L).status("ABSENT").build(),
                StudentAttendance.builder().studentId(1L).status("ABSENT").build()
        ));
        when(studentRepository.findAllById(any())).thenReturn(List.of(s1));

        List<LowAttendanceAlertResponse> alerts = attendanceService.getLowAttendanceAlerts(75.0, from, to);

        assertThat(alerts).hasSize(1);
        assertThat(alerts.get(0).attendancePercentage()).isEqualTo(25.0);
    }
}
