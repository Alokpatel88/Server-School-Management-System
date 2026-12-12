package com.sms.staff.api.dto;

import com.sms.staff.domain.Teacher;
import com.sms.staff.domain.TeacherSalary;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class StaffDto {
    private StaffDto() {}

    public record CreateTeacherRequest(
            @NotBlank String employeeCode,
            @NotBlank String firstName,
            String lastName,
            @NotBlank @Email String email,
            String phone,
            String gender,
            LocalDate dateOfBirth,
            String qualification,
            String designation,
            String department,
            String specialization,
            LocalDate joiningDate,
            @DecimalMin("0.00") BigDecimal baseSalary,
            String bankAccountNo,
            String ifscCode,
            String panNumber,
            String address,
            // Optional: auto-create login account for this teacher/principal
            boolean createLogin,
            String loginPassword,
            String loginRole // TEACHER or PRINCIPAL (defaults to TEACHER)
    ) {}

    public record UpdateTeacherRequest(
            @NotBlank String firstName,
            String lastName,
            String phone,
            String gender,
            LocalDate dateOfBirth,
            String qualification,
            String designation,
            String department,
            String specialization,
            @DecimalMin("0.00") BigDecimal baseSalary,
            String bankAccountNo,
            String ifscCode,
            String panNumber,
            String address,
            String status
    ) {}

    public record TeacherResponse(
            Long id,
            String employeeCode,
            String firstName,
            String lastName,
            String fullName,
            String email,
            String phone,
            String gender,
            LocalDate dateOfBirth,
            String qualification,
            String designation,
            String department,
            String specialization,
            LocalDate joiningDate,
            LocalDate leavingDate,
            BigDecimal baseSalary,
            String bankAccountNo,
            String ifscCode,
            String panNumber,
            String address,
            String status,
            Long userId,
            Instant createdAt
    ) {
        public static TeacherResponse from(Teacher t) {
            return new TeacherResponse(
                    t.getId(), t.getEmployeeCode(), t.getFirstName(), t.getLastName(), t.getFullName(),
                    t.getEmail(), t.getPhone(), t.getGender(), t.getDateOfBirth(), t.getQualification(),
                    t.getDesignation(), t.getDepartment(), t.getSpecialization(), t.getJoiningDate(),
                    t.getLeavingDate(), t.getBaseSalary(), t.getBankAccountNo(), t.getIfscCode(),
                    t.getPanNumber(), t.getAddress(), t.getStatus(), t.getUserId(), t.getCreatedAt()
            );
        }
    }

    public record UpsertSalaryRequest(
            @NotNull Long teacherId,
            @Min(1) @Max(12) int salaryMonth,
            @Min(2020) @Max(2100) int salaryYear,
            @NotNull @DecimalMin("0.00") BigDecimal basicSalary,
            @DecimalMin("0.00") BigDecimal allowances,
            @DecimalMin("0.00") BigDecimal bonus,
            @DecimalMin("0.00") BigDecimal deductions,
            String remarks
    ) {}

    public record MarkSalaryPaidRequest(
            @NotBlank String paymentMode, // BANK_TRANSFER, UPI, CASH, CHEQUE
            String transactionRef,
            String remarks
    ) {}

    public record SalaryResponse(
            Long id,
            Long teacherId,
            String teacherName,
            String employeeCode,
            int salaryMonth,
            int salaryYear,
            BigDecimal basicSalary,
            BigDecimal allowances,
            BigDecimal bonus,
            BigDecimal deductions,
            BigDecimal netSalary,
            String status,
            String paymentMode,
            String transactionRef,
            Instant paidAt,
            String remarks
    ) {
        public static SalaryResponse from(TeacherSalary s, Teacher t) {
            return new SalaryResponse(
                    s.getId(), s.getTeacherId(),
                    t != null ? t.getFullName() : "Teacher #" + s.getTeacherId(),
                    t != null ? t.getEmployeeCode() : "",
                    s.getSalaryMonth(), s.getSalaryYear(),
                    s.getBasicSalary(), s.getAllowances(), s.getBonus(), s.getDeductions(),
                    s.getNetSalary(), s.getStatus(), s.getPaymentMode(), s.getTransactionRef(),
                    s.getPaidAt(), s.getRemarks()
            );
        }
    }

    public record PayrollSummaryResponse(
            int salaryMonth,
            int salaryYear,
            int totalRecords,
            int paidCount,
            int pendingCount,
            BigDecimal totalPayrollAmount,
            BigDecimal totalPaidAmount,
            BigDecimal totalPendingAmount
    ) {}
}
