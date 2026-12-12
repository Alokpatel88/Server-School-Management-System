package com.sms.student.api.dto;

import com.sms.student.domain.Student;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record StudentResponse(
        Long id,
        String admissionNo,
        String rollNumber,
        String firstName,
        String lastName,
        String fullName,
        String gender,
        LocalDate dateOfBirth,
        String bloodGroup,
        String category,
        String aadhaarLast4,
        String classId,
        String section,
        String batchName,
        boolean hasPhoto,
        String photoUrl,
        String fatherName,
        String motherName,
        String parentName,
        String parentPhone,
        String parentEmail,
        String emergencyContact,
        String address,
        String city,
        String state,
        String pincode,
        LocalDate admissionDate,
        LocalDate leavingDate,
        String leavingReason,
        String tcNumber,
        Long userId,
        String status,
        BigDecimal totalFeeDue,
        Instant createdAt
) {
    public static StudentResponse from(Student s) {
        boolean hasPhoto = s.getPhotoStorageKey() != null && !s.getPhotoStorageKey().isBlank();
        return new StudentResponse(
                s.getId(), s.getAdmissionNo(), s.getRollNumber(), s.getFirstName(), s.getLastName(),
                s.getFullName(), s.getGender(), s.getDateOfBirth(), s.getBloodGroup(), s.getCategory(),
                s.getAadhaarLast4(), s.getClassId(), s.getSection(), s.getBatchName(),
                hasPhoto, hasPhoto ? "/api/v1/students/" + s.getId() + "/photo" : null,
                s.getFatherName(), s.getMotherName(), s.getParentName(), s.getParentPhone(),
                s.getParentEmail(), s.getEmergencyContact(), s.getAddress(), s.getCity(),
                s.getState(), s.getPincode(), s.getAdmissionDate(), s.getLeavingDate(),
                s.getLeavingReason(), s.getTcNumber(), s.getUserId(),
                s.getStatus(), s.getTotalFeeDue(), s.getCreatedAt()
        );
    }
}
