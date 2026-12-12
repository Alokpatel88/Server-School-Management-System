package com.sms.student.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentDocumentRepository extends JpaRepository<StudentDocument, Long> {
    List<StudentDocument> findByStudentIdOrderByCreatedAtDesc(Long studentId);
    Optional<StudentDocument> findByIdAndStudentId(Long id, Long studentId);
}
