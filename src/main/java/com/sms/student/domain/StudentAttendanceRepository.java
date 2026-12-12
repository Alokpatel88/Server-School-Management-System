package com.sms.student.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StudentAttendanceRepository extends JpaRepository<StudentAttendance, Long> {
    Optional<StudentAttendance> findByStudentIdAndAttendanceDate(Long studentId, LocalDate date);
    Optional<StudentAttendance> findByStudentIdAndSessionId(Long studentId, Long sessionId);
    List<StudentAttendance> findBySessionIdOrderByStudentIdAsc(Long sessionId);
    boolean existsBySessionId(Long sessionId);
    List<StudentAttendance> findByClassCodeIgnoreCaseAndAttendanceDateOrderByStudentIdAsc(String classCode, LocalDate date);
    List<StudentAttendance> findByClassCodeIgnoreCaseAndAttendanceDateBetweenOrderByAttendanceDateAsc(
            String classCode, LocalDate from, LocalDate to);
    List<StudentAttendance> findByStudentIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
            Long studentId, LocalDate from, LocalDate to);
    List<StudentAttendance> findByAttendanceDateBetween(LocalDate from, LocalDate to);
}
