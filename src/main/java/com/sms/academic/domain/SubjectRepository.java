package com.sms.academic.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubjectRepository extends JpaRepository<Subject, Long> {
    boolean existsByClassCodeIgnoreCaseAndSubjectCodeIgnoreCase(String classCode, String subjectCode);
    List<Subject> findByClassCodeIgnoreCaseOrderByNameAsc(String classCode);
}
