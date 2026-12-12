package com.sms.fee.service;

import com.sms.fee.api.dto.FeeLedgerResponse;
import com.sms.fee.domain.FeeLedger;
import com.sms.fee.domain.FeeLedgerRepository;
import com.sms.fee.domain.FeeStructure;
import com.sms.fee.domain.FeeStructureRepository;
import com.sms.shared.exception.BusinessException;
import com.sms.shared.exception.ResourceNotFoundException;
import com.sms.shared.response.PageResponse;
import com.sms.student.FeeSummaryRequest;
import com.sms.student.StudentInternalApi;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FeeLedgerService {

    private final FeeLedgerRepository ledgerRepository;
    private final FeeStructureRepository structureRepository;
    private final StudentInternalApi studentInternalApi;

    @Transactional
    public void createInitialLedgersForStudent(Long studentId, String classId, Long academicYearId) {
        List<FeeStructure> structures = (academicYearId != null)
                ? structureRepository.findByAcademicYearIdAndClassId(academicYearId, classId)
                : structureRepository.findByClassId(classId);

        if (structures.isEmpty()) return;

        LocalDate defaultDueDate = LocalDate.now().plusDays(30);
        for (FeeStructure fs : structures) {
            ledgerRepository.save(FeeLedger.builder()
                    .studentId(studentId)
                    .feeStructureId(fs.getId())
                    .dueAmount(fs.getAmount())
                    .discountAmount(BigDecimal.ZERO)
                    .lateFeeAmount(BigDecimal.ZERO)
                    .paidAmount(BigDecimal.ZERO)
                    .installmentNo(1)
                    .status("PENDING")
                    .dueDate(defaultDueDate)
                    .build());
        }
        syncStudentFeeSummary(studentId);
    }

    @Transactional
    public FeeLedgerResponse applyDiscount(Long ledgerId, BigDecimal discountAmount, String reason) {
        FeeLedger ledger = ledgerRepository.findById(ledgerId)
                .orElseThrow(() -> new ResourceNotFoundException("FeeLedger", ledgerId));
        if ("PAID".equals(ledger.getStatus())) {
            throw new BusinessException("LEDGER_ALREADY_PAID", "Cannot apply discount to a fully paid ledger.", HttpStatus.CONFLICT);
        }
        if (discountAmount.compareTo(ledger.getDueAmount()) > 0) {
            throw new BusinessException("INVALID_DISCOUNT", "Discount cannot exceed base due amount.", HttpStatus.BAD_REQUEST);
        }
        ledger.setDiscountAmount(discountAmount);
        ledger.setDiscountReason(reason);
        recalculateLedgerStatus(ledger);
        FeeLedger saved = ledgerRepository.save(ledger);
        syncStudentFeeSummary(saved.getStudentId());
        return FeeLedgerResponse.from(saved);
    }

    @Transactional
    public FeeLedgerResponse applyLateFee(Long ledgerId, BigDecimal lateFeeAmount) {
        FeeLedger ledger = ledgerRepository.findById(ledgerId)
                .orElseThrow(() -> new ResourceNotFoundException("FeeLedger", ledgerId));
        if ("PAID".equals(ledger.getStatus())) {
            throw new BusinessException("LEDGER_ALREADY_PAID", "Cannot apply late fee to a fully paid ledger.", HttpStatus.CONFLICT);
        }
        ledger.setLateFeeAmount(lateFeeAmount);
        recalculateLedgerStatus(ledger);
        FeeLedger saved = ledgerRepository.save(ledger);
        syncStudentFeeSummary(saved.getStudentId());
        return FeeLedgerResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<FeeLedgerResponse> getByStudent(Long studentId) {
        return ledgerRepository.findByStudentId(studentId).stream().map(FeeLedgerResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<FeeLedgerResponse> listByStatus(String status, Pageable pageable) {
        return PageResponse.from(ledgerRepository.findByStatus(status, pageable).map(FeeLedgerResponse::from));
    }

    @Transactional
    public int markOverdueFees(LocalDate today) {
        return ledgerRepository.markOverdueLedgers(today);
    }

    public void syncStudentFeeSummary(Long studentId) {
        BigDecimal pendingDue = ledgerRepository.sumPendingDueByStudentId(studentId).max(BigDecimal.ZERO);
        studentInternalApi.updateFeeSummary(studentId, new FeeSummaryRequest(pendingDue));
    }

    private void recalculateLedgerStatus(FeeLedger ledger) {
        if (ledger.getRemainingAmount().compareTo(BigDecimal.ZERO) == 0) {
            ledger.setStatus("PAID");
        } else if (ledger.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            ledger.setStatus("PARTIAL");
        } else if (ledger.getDueDate().isBefore(LocalDate.now())) {
            ledger.setStatus("OVERDUE");
        } else {
            ledger.setStatus("PENDING");
        }
    }
}
