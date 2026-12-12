package com.sms.academic.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentMarkRepository extends JpaRepository<StudentMark, Long> {
    Optional<StudentMark> findByExamIdAndStudentIdAndSubjectId(Long examId, Long studentId, Long subjectId);
    List<StudentMark> findByExamIdAndStudentId(Long examId, Long studentId);
    List<StudentMark> findByExamId(Long examId);
    List<StudentMark> findByStudentIdAndExamIdIn(Long studentId, List<Long> examIds);
}
