package com.sms.staff.service;

import com.sms.shared.exception.BusinessException;
import com.sms.shared.exception.ResourceNotFoundException;
import com.sms.staff.api.dto.StaffDto.*;
import com.sms.staff.domain.Teacher;
import com.sms.staff.domain.TeacherRepository;
import com.sms.staff.domain.TeacherSalary;
import com.sms.staff.domain.TeacherSalaryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TeacherSalaryService {

    private final TeacherSalaryRepository salaryRepository;
    private final TeacherRepository teacherRepository;

    @Transactional
    public SalaryResponse create(UpsertSalaryRequest req) {
        Teacher teacher = teacherRepository.findById(req.teacherId())
                .orElseThrow(() -> new ResourceNotFoundException("Teacher", req.teacherId()));

        if (salaryRepository.existsByTeacherIdAndSalaryMonthAndSalaryYear(req.teacherId(), req.salaryMonth(), req.salaryYear())) {
            throw new BusinessException("SALARY_ALREADY_EXISTS",
                    "Salary record already exists for this teacher and month/year", HttpStatus.CONFLICT);
        }

        TeacherSalary salary = TeacherSalary.builder()
                .teacherId(req.teacherId())
                .salaryMonth(req.salaryMonth())
                .salaryYear(req.salaryYear())
                .basicSalary(req.basicSalary())
                .allowances(req.allowances() != null ? req.allowances() : BigDecimal.ZERO)
                .bonus(req.bonus() != null ? req.bonus() : BigDecimal.ZERO)
                .deductions(req.deductions() != null ? req.deductions() : BigDecimal.ZERO)
                .status("PENDING")
                .remarks(req.remarks())
                .build();
        salary.recalculateNet();
        return SalaryResponse.from(salaryRepository.save(salary), teacher);
    }

    /** Generates PENDING monthly salary drafts for all ACTIVE teachers using their baseSalary */
    @Transactional
    public List<SalaryResponse> generateMonthlyPayroll(int month, int year) {
        List<Teacher> activeTeachers = teacherRepository.findByStatus("ACTIVE");
        List<SalaryResponse> created = new ArrayList<>();
        for (Teacher t : activeTeachers) {
            if (!salaryRepository.existsByTeacherIdAndSalaryMonthAndSalaryYear(t.getId(), month, year)) {
                TeacherSalary s = TeacherSalary.builder()
                        .teacherId(t.getId())
                        .salaryMonth(month)
                        .salaryYear(year)
                        .basicSalary(t.getBaseSalary())
                        .allowances(BigDecimal.ZERO)
                        .bonus(BigDecimal.ZERO)
                        .deductions(BigDecimal.ZERO)
                        .status("PENDING")
                        .build();
                s.recalculateNet();
                created.add(SalaryResponse.from(salaryRepository.save(s), t));
            }
        }
        return created;
    }

    @Transactional
    public SalaryResponse update(Long id, UpsertSalaryRequest req) {
        TeacherSalary s = salaryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TeacherSalary", id));
        s.setBasicSalary(req.basicSalary());
        s.setAllowances(req.allowances() != null ? req.allowances() : BigDecimal.ZERO);
        s.setBonus(req.bonus() != null ? req.bonus() : BigDecimal.ZERO);
        s.setDeductions(req.deductions() != null ? req.deductions() : BigDecimal.ZERO);
        s.setRemarks(req.remarks());
        s.recalculateNet();
        Teacher t = teacherRepository.findById(s.getTeacherId()).orElse(null);
        return SalaryResponse.from(salaryRepository.save(s), t);
    }

    @Transactional
    public SalaryResponse markPaid(Long id, MarkSalaryPaidRequest req) {
        TeacherSalary s = salaryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TeacherSalary", id));
        s.setStatus("PAID");
        s.setPaymentMode(req.paymentMode().trim().toUpperCase());
        s.setTransactionRef(req.transactionRef());
        if (req.remarks() != null) s.setRemarks(req.remarks());
        s.setPaidAt(Instant.now());
        Teacher t = teacherRepository.findById(s.getTeacherId()).orElse(null);
        return SalaryResponse.from(salaryRepository.save(s), t);
    }

    @Transactional(readOnly = true)
    public List<SalaryResponse> listByPeriod(int month, int year) {
        List<TeacherSalary> list = salaryRepository.findBySalaryMonthAndSalaryYearOrderByTeacherIdAsc(month, year);
        Map<Long, Teacher> teachers = teacherRepository.findAllById(
                list.stream().map(TeacherSalary::getTeacherId).collect(Collectors.toSet())
        ).stream().collect(Collectors.toMap(Teacher::getId, Function.identity()));
        return list.stream().map(s -> SalaryResponse.from(s, teachers.get(s.getTeacherId()))).toList();
    }

    @Transactional(readOnly = true)
    public List<SalaryResponse> listByTeacher(Long teacherId) {
        Teacher t = teacherRepository.findById(teacherId)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher", teacherId));
        return salaryRepository.findByTeacherIdOrderBySalaryYearDescSalaryMonthDesc(teacherId)
                .stream().map(s -> SalaryResponse.from(s, t)).toList();
    }

    @Transactional(readOnly = true)
    public PayrollSummaryResponse getSummary(int month, int year) {
        List<TeacherSalary> list = salaryRepository.findBySalaryMonthAndSalaryYearOrderByTeacherIdAsc(month, year);
        int paid = 0, pending = 0;
        BigDecimal total = BigDecimal.ZERO, paidAmt = BigDecimal.ZERO, pendingAmt = BigDecimal.ZERO;
        for (TeacherSalary s : list) {
            total = total.add(s.getNetSalary());
            if ("PAID".equalsIgnoreCase(s.getStatus())) {
                paid++;
                paidAmt = paidAmt.add(s.getNetSalary());
            } else {
                pending++;
                pendingAmt = pendingAmt.add(s.getNetSalary());
            }
        }
        return new PayrollSummaryResponse(month, year, list.size(), paid, pending, total, paidAmt, pendingAmt);
    }
}
