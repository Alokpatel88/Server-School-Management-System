package com.sms.student.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentActivityLogRepository extends JpaRepository<StudentActivityLog, Long> {
    Page<StudentActivityLog> findByStudentIdOrderByCreatedAtDesc(Long studentId, Pageable pageable);
}
