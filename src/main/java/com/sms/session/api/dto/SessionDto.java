package com.sms.session.api.dto;

import com.sms.session.domain.ClassSession;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public final class SessionDto {
    private SessionDto() {}

    public record SessionRequest(
            Long academicYearId,
            @NotBlank String classCode,
            String section,
            String batchName,
            Long subjectId,
            @NotNull Long teacherId,
            String classroom,
            @NotNull LocalDate sessionDate,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            String remarks
    ) {}

    public record RescheduleSessionRequest(
            @NotNull LocalDate newDate,
            @NotNull LocalTime newStartTime,
            @NotNull LocalTime newEndTime,
            Long newTeacherId,
            String newClassroom,
            String reason
    ) {}

    public record CancelSessionRequest(
            String reason
    ) {}

    public record SessionResponse(
            Long id,
            Long academicYearId,
            String classCode,
            String section,
            String batchName,
            Long subjectId,
            Long teacherId,
            String classroom,
            LocalDate sessionDate,
            LocalTime startTime,
            LocalTime endTime,
            String status,
            Long rescheduledFromId,
            String cancellationReason,
            String remarks,
            Instant createdAt
    ) {
        public static SessionResponse from(ClassSession s) {
            return new SessionResponse(
                    s.getId(), s.getAcademicYearId(), s.getClassCode(), s.getSection(),
                    s.getBatchName(), s.getSubjectId(), s.getTeacherId(), s.getClassroom(),
                    s.getSessionDate(), s.getStartTime(), s.getEndTime(), s.getStatus(),
                    s.getRescheduledFromId(), s.getCancellationReason(), s.getRemarks(),
                    s.getCreatedAt()
            );
        }
    }
}
