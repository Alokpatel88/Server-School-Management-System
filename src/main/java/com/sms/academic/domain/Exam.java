package com.sms.academic.domain;

import com.sms.shared.audit.BaseAuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDate;

@Entity
@Table(name = "exams")
@SQLDelete(sql = "UPDATE exams SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Exam extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "academic_year_id", nullable = false)
    private Long academicYearId;

    @Column(name = "class_code", nullable = false, length = 40)
    private String classCode;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    /** CLASS_TEST, UNIT_TEST, QUARTERLY, HALF_YEARLY, PRE_BOARD, YEARLY */
    @Column(name = "exam_type", nullable = false, length = 30)
    private String examType;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    /** SCHEDULED, ONGOING, PUBLISHED */
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private String status = "SCHEDULED";

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;
}
