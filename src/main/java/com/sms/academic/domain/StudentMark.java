package com.sms.academic.domain;

import com.sms.shared.audit.BaseAuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;

@Entity
@Table(name = "student_marks")
@SQLDelete(sql = "UPDATE student_marks SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentMark extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "exam_id", nullable = false)
    private Long examId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "subject_id", nullable = false)
    private Long subjectId;

    @Column(name = "marks_obtained", nullable = false, precision = 6, scale = 2)
    @Builder.Default
    private BigDecimal marksObtained = BigDecimal.ZERO;

    @Column(name = "max_marks", nullable = false, precision = 6, scale = 2)
    @Builder.Default
    private BigDecimal maxMarks = new BigDecimal("100.00");

    @Column(name = "absent", nullable = false)
    @Builder.Default
    private boolean absent = false;

    @Column(name = "grade", length = 10)
    private String grade;

    @Column(name = "remarks", length = 255)
    private String remarks;
}
