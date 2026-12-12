package com.sms.notification.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {
    boolean existsByDedupKey(String dedupKey);
    Page<NotificationLog> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);
    Page<NotificationLog> findByStudentIdOrderByCreatedAtDesc(Long studentId, Pageable pageable);
    Page<NotificationLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
    List<NotificationLog> findTop50ByStatusAndRetryCountLessThanAndNextRetryAtBeforeOrderByCreatedAtAsc(
            String status, int maxRetries, Instant now);
    long countByStatus(String status);
}
