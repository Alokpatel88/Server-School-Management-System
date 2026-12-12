package com.sms.academic.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamRepository extends JpaRepository<Exam, Long> {
    List<Exam> findByAcademicYearIdAndClassCodeIgnoreCaseOrderByStartDateAscIdAsc(Long academicYearId, String classCode);
    List<Exam> findByClassCodeIgnoreCaseOrderByStartDateDescIdDesc(String classCode);
    List<Exam> findByAcademicYearIdOrderByStartDateAscIdAsc(Long academicYearId);
}
