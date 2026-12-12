package com.sms.student.domain;

import com.sms.shared.audit.BaseAuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDate;

@Entity
@Table(name = "student_attendance")
@SQLDelete(sql = "UPDATE student_attendance SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentAttendance extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "class_code", nullable = false, length = 40)
    private String classCode;

    @Column(name = "section", length = 20)
    private String section;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;

    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private String status = "PRESENT";

    @Column(name = "session_id")
    private Long sessionId;

    @Column(name = "remarks", length = 255)
    private String remarks;
}
