package com.sms.session.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface ClassSessionRepository extends JpaRepository<ClassSession, Long>, JpaSpecificationExecutor<ClassSession> {

    @Query("""
        SELECT s FROM ClassSession s
        WHERE s.teacherId = :teacherId
          AND s.sessionDate = :date
          AND s.status NOT IN ('CANCELLED', 'RESCHEDULED')
          AND (:excludeId IS NULL OR s.id <> :excludeId)
          AND s.startTime < :endTime
          AND s.endTime > :startTime
        """)
    List<ClassSession> findTeacherConflicts(
            @Param("teacherId") Long teacherId,
            @Param("date") LocalDate date,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("excludeId") Long excludeId);

    @Query("""
        SELECT s FROM ClassSession s
        WHERE LOWER(s.classroom) = LOWER(:classroom)
          AND s.sessionDate = :date
          AND s.status NOT IN ('CANCELLED', 'RESCHEDULED')
          AND (:excludeId IS NULL OR s.id <> :excludeId)
          AND s.startTime < :endTime
          AND s.endTime > :startTime
        """)
    List<ClassSession> findClassroomConflicts(
            @Param("classroom") String classroom,
            @Param("date") LocalDate date,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("excludeId") Long excludeId);

    @Query("""
        SELECT s FROM ClassSession s
        WHERE LOWER(s.classCode) = LOWER(:classCode)
          AND (:section IS NULL OR LOWER(COALESCE(s.section, '')) = LOWER(CAST(:section AS string)))
          AND s.sessionDate = :date
          AND s.status NOT IN ('CANCELLED', 'RESCHEDULED')
          AND (:excludeId IS NULL OR s.id <> :excludeId)
          AND s.startTime < :endTime
          AND s.endTime > :startTime
        """)
    List<ClassSession> findClassConflicts(
            @Param("classCode") String classCode,
            @Param("section") String section,
            @Param("date") LocalDate date,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("excludeId") Long excludeId);
}
