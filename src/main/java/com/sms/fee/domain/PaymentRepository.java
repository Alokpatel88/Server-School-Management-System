package com.sms.fee.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Page<Payment> findByStudentIdOrderByPaidAtDesc(Long studentId, Pageable pageable);
    boolean existsByReversedPaymentId(Long paymentId);
    List<Payment> findByPaidAtBetweenOrderByPaidAtDesc(Instant from, Instant to);
}
