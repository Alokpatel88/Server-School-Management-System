package com.sms.school.api.dto;

import com.sms.school.domain.AcademicYear;

import java.time.LocalDate;

public record AcademicYearResponse(
        Long id,
        String name,
        LocalDate startDate,
        LocalDate endDate,
        boolean active
) {
    public static AcademicYearResponse from(AcademicYear a) {
        return new AcademicYearResponse(a.getId(), a.getName(), a.getStartDate(), a.getEndDate(), a.isActive());
    }
}
