package com.sms.school.domain;

import com.sms.shared.audit.BaseAuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "schools", schema = "public")
@SQLDelete(sql = "UPDATE public.schools SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class School extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "school_code", nullable = false, length = 40)
    private String schoolCode;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "board", length = 40)
    @Builder.Default
    private String board = "CBSE";

    @Column(name = "affiliation_no", length = 80)
    private String affiliationNo;

    @Column(name = "principal_name", length = 150)
    private String principalName;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "phone", length = 30)
    private String phone;

    @Column(name = "website", length = 200)
    private String website;

    @Column(name = "address", columnDefinition = "TEXT")
    private String address;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "state", length = 100)
    private String state;

    @Column(name = "pincode", length = 20)
    private String pincode;

    @Column(name = "subscription_plan", nullable = false, length = 30)
    @Builder.Default
    private String subscriptionPlan = "GROWTH";

    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private String status = "ACTIVE";
}
