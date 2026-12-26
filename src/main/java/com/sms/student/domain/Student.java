package com.sms.student.domain;

import com.sms.shared.audit.BaseAuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "students")
@SQLDelete(sql = "UPDATE students SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Student extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "admission_no", nullable = false, length = 60)
    private String admissionNo;

    @Column(name = "roll_number", length = 30)
    private String rollNumber;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", length = 100)
    private String lastName;

    @Column(name = "gender", length = 20)
    private String gender;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "blood_group", length = 10)
    private String bloodGroup;

    @Column(name = "category", length = 30)
    private String category;

    @Column(name = "aadhaar_last4", length = 4)
    private String aadhaarLast4;

    @Column(name = "class_id", nullable = false, length = 40)
    private String classId;

    @Column(name = "section", length = 20)
    private String section;

    @Column(name = "father_name", length = 150)
    private String fatherName;

    @Column(name = "mother_name", length = 150)
    private String motherName;

    @Column(name = "parent_name", length = 150)
    private String parentName;

    @Column(name = "parent_phone", length = 30)
    private String parentPhone;

    @Column(name = "parent_email", length = 150)
    private String parentEmail;

    @Column(name = "emergency_contact", length = 30)
    private String emergencyContact;

    @Column(name = "address", columnDefinition = "TEXT")
    private String address;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "state", length = 100)
    private String state;

    @Column(name = "pincode", length = 20)
    private String pincode;

    @Column(name = "admission_date")
    private LocalDate admissionDate;

    @Column(name = "leaving_date")
    private LocalDate leavingDate;

    @Column(name = "leaving_reason", columnDefinition = "TEXT")
    private String leavingReason;

    @Column(name = "tc_number", length = 80)
    private String tcNumber;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private String status = "ACTIVE";

    @Column(name = "total_fee_due", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal totalFeeDue = BigDecimal.ZERO;


    @Column(name = "batch_name", length = 60)
    private String batchName;

    @Column(name = "photo_storage_key", length = 500)
    private String photoStorageKey;

    @Column(name = "photo_content_type", length = 100)
    private String photoContentType;

    public String getFullName() {
        return (lastName == null || lastName.isBlank()) ? firstName : firstName + " " + lastName;
    }
    
    
}
