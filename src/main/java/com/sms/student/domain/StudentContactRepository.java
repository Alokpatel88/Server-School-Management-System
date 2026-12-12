package com.sms.student.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentContactRepository extends JpaRepository<StudentContact, Long> {
    List<StudentContact> findByStudentIdOrderByPrimaryContactDescIdAsc(Long studentId);
    Optional<StudentContact> findByIdAndStudentId(Long id, Long studentId);
    Optional<StudentContact> findFirstByStudentIdAndPrimaryContactTrue(Long studentId);
}
