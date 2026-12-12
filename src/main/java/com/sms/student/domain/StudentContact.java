package com.sms.student.domain;

import com.sms.shared.audit.BaseAuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "student_contacts")
@SQLDelete(sql = "UPDATE student_contacts SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentContact extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "relation", nullable = false, length = 40)
    private String relation;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "phone", nullable = false, length = 30)
    private String phone;

    @Column(name = "whatsapp_number", length = 30)
    private String whatsappNumber;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "is_primary", nullable = false)
    @Builder.Default
    private boolean primaryContact = false;

    @Column(name = "whatsapp_consent", nullable = false)
    @Builder.Default
    private boolean whatsappConsent = true;

    @Column(name = "sms_consent", nullable = false)
    @Builder.Default
    private boolean smsConsent = true;

    @Column(name = "email_consent", nullable = false)
    @Builder.Default
    private boolean emailConsent = true;
}
