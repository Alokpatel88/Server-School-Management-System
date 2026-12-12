package com.sms.student.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record SchoolClassRequest(
        @NotBlank String classCode,
        @NotBlank String displayName,
        String section,
        Long classTeacherId,
        String roomNumber,
        @Min(1) Integer maxCapacity,
        Long academicYearId
) {}
