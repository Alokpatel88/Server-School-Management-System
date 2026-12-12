package com.sms.staff.domain;

import com.sms.shared.audit.BaseAuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "teacher_salaries")
@SQLDelete(sql = "UPDATE teacher_salaries SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeacherSalary extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "teacher_id", nullable = false)
    private Long teacherId;

    @Column(name = "salary_month", nullable = false)
    private int salaryMonth;

    @Column(name = "salary_year", nullable = false)
    private int salaryYear;

    @Column(name = "basic_salary", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal basicSalary = BigDecimal.ZERO;

    @Column(name = "allowances", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal allowances = BigDecimal.ZERO;

    @Column(name = "bonus", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal bonus = BigDecimal.ZERO;

    @Column(name = "deductions", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal deductions = BigDecimal.ZERO;

    @Column(name = "net_salary", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal netSalary = BigDecimal.ZERO;

    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private String status = "PENDING";

    @Column(name = "payment_mode", length = 30)
    private String paymentMode;

    @Column(name = "transaction_ref", length = 120)
    private String transactionRef;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    public void recalculateNet() {
        BigDecimal b = basicSalary != null ? basicSalary : BigDecimal.ZERO;
        BigDecimal a = allowances != null ? allowances : BigDecimal.ZERO;
        BigDecimal bn = bonus != null ? bonus : BigDecimal.ZERO;
        BigDecimal d = deductions != null ? deductions : BigDecimal.ZERO;
        this.netSalary = b.add(a).add(bn).subtract(d);
    }
}
