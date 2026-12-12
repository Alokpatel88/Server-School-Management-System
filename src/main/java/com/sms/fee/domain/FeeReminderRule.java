package com.sms.fee.domain;

import com.sms.shared.audit.BaseAuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "fee_reminder_rules")
@SQLDelete(sql = "UPDATE fee_reminder_rules SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeeReminderRule extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rule_code", nullable = false, length = 50)
    private String ruleCode;

    /** Days relative to dueDate: negative = before due, 0 = on due date, positive = overdue */
    @Column(name = "offset_days", nullable = false)
    private int offsetDays;

    @Column(name = "channel", nullable = false, length = 20)
    @Builder.Default
    private String channel = "WHATSAPP";

    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
