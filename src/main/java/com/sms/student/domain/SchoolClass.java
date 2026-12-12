package com.sms.student.domain;

import com.sms.shared.audit.BaseAuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "school_classes")
@SQLDelete(sql = "UPDATE school_classes SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SchoolClass extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "class_code", nullable = false, length = 40)
    private String classCode;

    @Column(name = "display_name", nullable = false, length = 100)
    private String displayName;

    @Column(name = "section", nullable = false, length = 20)
    @Builder.Default
    private String section = "A";

    @Column(name = "class_teacher_id")
    private Long classTeacherId;

    @Column(name = "room_number", length = 30)
    private String roomNumber;

    @Column(name = "max_capacity", nullable = false)
    @Builder.Default
    private int maxCapacity = 40;

    @Column(name = "academic_year_id")
    private Long academicYearId;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
