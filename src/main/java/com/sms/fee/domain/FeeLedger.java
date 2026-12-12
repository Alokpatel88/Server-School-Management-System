package com.sms.fee.domain;

import com.sms.shared.audit.BaseAuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "fee_ledgers")
@SQLDelete(sql = "UPDATE fee_ledgers SET deleted = true WHERE id = ? AND version = ?")
@SQLRestriction("deleted = false")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeeLedger extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "fee_structure_id", nullable = false)
    private Long feeStructureId;

    @Column(name = "due_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal dueAmount;

    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "late_fee_amount", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal lateFeeAmount = BigDecimal.ZERO;

    @Column(name = "installment_no", nullable = false)
    @Builder.Default
    private int installmentNo = 1;

    @Column(name = "discount_reason", length = 200)
    private String discountReason;

    @Column(name = "paid_amount", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private String status = "PENDING";

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    /** Net Payable = dueAmount - discountAmount + lateFeeAmount (floored at 0) */
    public BigDecimal getNetDueAmount() {
        BigDecimal d = dueAmount != null ? dueAmount : BigDecimal.ZERO;
        BigDecimal disc = discountAmount != null ? discountAmount : BigDecimal.ZERO;
        BigDecimal late = lateFeeAmount != null ? lateFeeAmount : BigDecimal.ZERO;
        return d.subtract(disc).add(late).max(BigDecimal.ZERO);
    }

    public BigDecimal getRemainingAmount() {
        BigDecimal paid = paidAmount != null ? paidAmount : BigDecimal.ZERO;
        return getNetDueAmount().subtract(paid).max(BigDecimal.ZERO);
    }
}
