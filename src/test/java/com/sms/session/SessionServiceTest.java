package com.sms.session;

import com.sms.session.api.dto.SessionDto.*;
import com.sms.session.domain.ClassSession;
import com.sms.session.domain.ClassSessionRepository;
import com.sms.session.service.SessionService;
import com.sms.shared.exception.BusinessException;
import com.sms.student.AttendanceInternalApi;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SessionServiceTest {

    @Mock private ClassSessionRepository sessionRepository;
    @Mock private AttendanceInternalApi attendanceInternalApi;

    @InjectMocks private SessionService sessionService;

    @Test
    void rejectsInvalidTimeRange() {
        SessionRequest req = new SessionRequest(1L, "10", "A", null, 1L, 5L, "Room 101",
                LocalDate.of(2026, 12, 15), LocalTime.of(10, 0), LocalTime.of(9, 30), null);

        assertThatThrownBy(() -> sessionService.create(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("endTime must be after startTime");
    }

    @Test
    void rejectsTeacherDoubleBooking() {
        LocalDate date = LocalDate.of(2026, 12, 15);
        when(sessionRepository.findTeacherConflicts(5L, date, LocalTime.of(9, 0), LocalTime.of(10, 0), null))
                .thenReturn(List.of(ClassSession.builder().id(99L).build()));

        SessionRequest req = new SessionRequest(1L, "10", "A", null, 1L, 5L, "Room 101",
                date, LocalTime.of(9, 0), LocalTime.of(10, 0), null);

        assertThatThrownBy(() -> sessionService.create(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Teacher is already assigned");
    }

    @Test
    void blocksDeleteWhenAttendanceExists() {
        ClassSession existing = ClassSession.builder().id(10L).status("SCHEDULED").build();
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(attendanceInternalApi.hasAttendanceForSession(10L)).thenReturn(true);

        assertThatThrownBy(() -> sessionService.softDelete(10L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("recorded attendance");
    }

    @Test
    void reschedulesSessionAndLinksHistory() {
        LocalDate newDate = LocalDate.of(2026, 12, 20);
        ClassSession oldSession = ClassSession.builder()
                .id(10L).classCode("10").section("A").teacherId(5L).classroom("Room 101")
                .sessionDate(LocalDate.of(2026, 12, 15)).startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(10, 0)).status("SCHEDULED").build();

        when(sessionRepository.findById(10L)).thenReturn(Optional.of(oldSession));
        when(sessionRepository.findTeacherConflicts(5L, newDate, LocalTime.of(11, 0), LocalTime.of(12, 0), 10L)).thenReturn(List.of());
        when(sessionRepository.findClassroomConflicts("Room 101", newDate, LocalTime.of(11, 0), LocalTime.of(12, 0), 10L)).thenReturn(List.of());
        when(sessionRepository.findClassConflicts("10", "A", newDate, LocalTime.of(11, 0), LocalTime.of(12, 0), 10L)).thenReturn(List.of());
        when(sessionRepository.save(any(ClassSession.class))).thenAnswer(inv -> inv.getArgument(0));

        SessionResponse res = sessionService.reschedule(10L, new RescheduleSessionRequest(
                newDate, LocalTime.of(11, 0), LocalTime.of(12, 0), null, null, "Teacher on leave"));

        assertThat(oldSession.getStatus()).isEqualTo("RESCHEDULED");
        assertThat(res.rescheduledFromId()).isEqualTo(10L);
        assertThat(res.status()).isEqualTo("SCHEDULED");
    }
}
