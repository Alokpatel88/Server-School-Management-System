package com.sms.academic.domain;

import com.sms.shared.audit.BaseAuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;

@Entity
@Table(name = "subjects")
@SQLDelete(sql = "UPDATE subjects SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Subject extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "class_code", nullable = false, length = 40)
    private String classCode;

    @Column(name = "subject_code", nullable = false, length = 40)
    private String subjectCode;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "subject_type", nullable = false, length = 30)
    @Builder.Default
    private String subjectType = "THEORY";

    @Column(name = "max_marks", nullable = false, precision = 6, scale = 2)
    @Builder.Default
    private BigDecimal maxMarks = new BigDecimal("100.00");

    @Column(name = "passing_marks", nullable = false, precision = 6, scale = 2)
    @Builder.Default
    private BigDecimal passingMarks = new BigDecimal("33.00");

    @Column(name = "is_default", nullable = false)
    @Builder.Default
    private boolean defaultSubject = false;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
