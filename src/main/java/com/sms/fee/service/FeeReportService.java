package com.sms.fee.service;

import com.sms.fee.api.dto.FeeAdvancedDto.*;
import com.sms.fee.api.dto.FeeReportResponse;
import com.sms.fee.domain.FeeLedger;
import com.sms.fee.domain.FeeLedgerRepository;
import com.sms.fee.domain.Payment;
import com.sms.fee.domain.PaymentRepository;
import com.sms.student.StudentInternalApi;
import com.sms.student.StudentSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

@Service
@RequiredArgsConstructor
public class FeeReportService {

    private final FeeLedgerRepository ledgerRepository;
    private final PaymentRepository paymentRepository;
    private final StudentInternalApi studentInternalApi;

    @Transactional(readOnly = true)
    public FeeReportResponse getSummaryReport() {
        BigDecimal totalDue = ledgerRepository.sumTotalDue();
        BigDecimal totalCollected = ledgerRepository.sumTotalCollected();
        BigDecimal totalPending = totalDue.subtract(totalCollected).max(BigDecimal.ZERO);
        return new FeeReportResponse(totalDue, totalCollected, totalPending);
    }

    @Transactional(readOnly = true)
    public List<DefaulterRow> getDefaulters() {
        List<FeeLedger> unpaid = ledgerRepository.findByStatusIn(List.of("OVERDUE", "PARTIAL", "PENDING"));
        List<DefaulterRow> rows = new ArrayList<>();
        for (FeeLedger l : unpaid) {
            if (l.getRemainingAmount().compareTo(BigDecimal.ZERO) <= 0) continue;
            if (!"OVERDUE".equalsIgnoreCase(l.getStatus()) && !l.getDueDate().isBefore(LocalDate.now())) continue;
            StudentSummary st = studentInternalApi.getStudentSummary(l.getStudentId());
            rows.add(new DefaulterRow(
                    l.getId(), st.id(), st.admissionNo(), st.fullName(), st.classId(),
                    l.getNetDueAmount(), l.getPaidAmount(), l.getRemainingAmount(),
                    l.getDueDate(), l.getStatus()
            ));
        }
        rows.sort(Comparator.comparing(DefaulterRow::remainingAmount).reversed());
        return rows;
    }

    @Transactional(readOnly = true)
    public MonthlyCollectionReport getMonthlyCollectionReport(int year) {
        Instant from = LocalDate.of(year, 1, 1).atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant to = LocalDate.of(year, 12, 31).atTime(23, 59, 59).toInstant(ZoneOffset.UTC);
        List<Payment> payments = paymentRepository.findByPaidAtBetweenOrderByPaidAtDesc(from, to);

        Map<Integer, BigDecimal> sumByMonth = new HashMap<>();
        Map<Integer, Integer> countByMonth = new HashMap<>();
        for (int m = 1; m <= 12; m++) {
            sumByMonth.put(m, BigDecimal.ZERO);
            countByMonth.put(m, 0);
        }

        BigDecimal yearlyTotal = BigDecimal.ZERO;
        for (Payment p : payments) {
            int month = p.getPaidAt().atZone(ZoneOffset.UTC).getMonthValue();
            sumByMonth.put(month, sumByMonth.get(month).add(p.getAmount()));
            countByMonth.put(month, countByMonth.get(month) + 1);
            yearlyTotal = yearlyTotal.add(p.getAmount());
        }

        List<MonthlyCollectionPoint> points = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            points.add(new MonthlyCollectionPoint(m, sumByMonth.get(m), countByMonth.get(m)));
        }
        return new MonthlyCollectionReport(year, yearlyTotal, points);
    }
}
