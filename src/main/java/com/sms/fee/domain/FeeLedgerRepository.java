package com.sms.fee.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface FeeLedgerRepository extends JpaRepository<FeeLedger, Long> {

    List<FeeLedger> findByStudentId(Long studentId);

    Page<FeeLedger> findByStatus(String status, Pageable pageable);

    List<FeeLedger> findByStatusIn(Collection<String> statuses);

    @Query("SELECT COALESCE(SUM((l.dueAmount - l.discountAmount + l.lateFeeAmount) - l.paidAmount), 0) " +
            "FROM FeeLedger l WHERE l.studentId = :studentId AND l.status <> 'PAID'")
    BigDecimal sumPendingDueByStudentId(Long studentId);

    @Modifying
    @Query("UPDATE FeeLedger l SET l.status = 'OVERDUE' WHERE l.status IN ('PENDING', 'PARTIAL') AND l.dueDate < :today")
    int markOverdueLedgers(LocalDate today);

    @Query("SELECT COALESCE(SUM(l.dueAmount - l.discountAmount + l.lateFeeAmount), 0) FROM FeeLedger l")
    BigDecimal sumTotalDue();

    @Query("SELECT COALESCE(SUM(l.paidAmount), 0) FROM FeeLedger l")
    BigDecimal sumTotalCollected();
}
