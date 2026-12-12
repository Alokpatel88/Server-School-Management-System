package com.sms.student.api.dto;

import com.sms.student.domain.SchoolClass;

public record SchoolClassResponse(
        Long id,
        String classCode,
        String displayName,
        String section,
        Long classTeacherId,
        String roomNumber,
        int maxCapacity,
        Long academicYearId,
        boolean active,
        long activeStudentCount,
        String studentsEndpoint
) {
    public static SchoolClassResponse from(SchoolClass c, long studentCount) {
        return new SchoolClassResponse(
                c.getId(), c.getClassCode(), c.getDisplayName(), c.getSection(),
                c.getClassTeacherId(), c.getRoomNumber(), c.getMaxCapacity(),
                c.getAcademicYearId(), c.isActive(), studentCount,
                "/api/v1/classes/" + c.getClassCode() + "/students?section=" + c.getSection()
        );
    }
}
