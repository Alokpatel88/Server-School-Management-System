package com.sms.session.domain;

import com.sms.shared.audit.BaseAuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "class_sessions")
@SQLDelete(sql = "UPDATE class_sessions SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassSession extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "academic_year_id")
    private Long academicYearId;

    @Column(name = "class_code", nullable = false, length = 40)
    private String classCode;

    @Column(name = "section", length = 20)
    private String section;

    @Column(name = "batch_name", length = 60)
    private String batchName;

    @Column(name = "subject_id")
    private Long subjectId;

    @Column(name = "teacher_id", nullable = false)
    private Long teacherId;

    @Column(name = "classroom", length = 60)
    private String classroom;

    @Column(name = "session_date", nullable = false)
    private LocalDate sessionDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    /** SCHEDULED, ONGOING, COMPLETED, CANCELLED, RESCHEDULED */
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private String status = "SCHEDULED";

    @Column(name = "rescheduled_from_id")
    private Long rescheduledFromId;

    @Column(name = "cancellation_reason", columnDefinition = "TEXT")
    private String cancellationReason;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;
}
