package com.sms.student.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

public record CreateStudentRequest(
        @NotBlank String admissionNo,
        @NotBlank String firstName,
        String lastName,
        @NotBlank String classId,
        String section,
        String batchName,
        String rollNumber,
        String gender,
        LocalDate dateOfBirth,
        String bloodGroup,
        String category,
        String aadhaarLast4,
        String fatherName,
        String motherName,
        String parentName,
        String parentPhone,
        @Email String parentEmail,
        String emergencyContact,
        String address,
        String city,
        String state,
        String pincode,
        LocalDate admissionDate,
        Long academicYearId,
        @Email String studentLoginEmail,
        String studentLoginPassword
) {}
