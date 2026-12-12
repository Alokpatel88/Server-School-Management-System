package com.sms.student.api.dto;

import com.sms.student.domain.StudentActivityLog;
import com.sms.student.domain.StudentContact;
import com.sms.student.domain.StudentDocument;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

public final class StudentProfileDto {
    private StudentProfileDto() {}

    public record ContactRequest(
            @NotBlank String relation, // FATHER, MOTHER, GUARDIAN
            @NotBlank String name,
            @NotBlank String phone,
            String whatsappNumber,
            @Email String email,
            boolean primaryContact,
            Boolean whatsappConsent,
            Boolean smsConsent,
            Boolean emailConsent
    ) {}

    public record ContactResponse(
            Long id,
            Long studentId,
            String relation,
            String name,
            String phone,
            String whatsappNumber,
            String email,
            boolean primaryContact,
            boolean whatsappConsent,
            boolean smsConsent,
            boolean emailConsent
    ) {
        public static ContactResponse from(StudentContact c) {
            return new ContactResponse(
                    c.getId(), c.getStudentId(), c.getRelation(), c.getName(), c.getPhone(),
                    c.getWhatsappNumber(), c.getEmail(), c.isPrimaryContact(),
                    c.isWhatsappConsent(), c.isSmsConsent(), c.isEmailConsent()
            );
        }
    }

    public record DocumentResponse(
            Long id,
            Long studentId,
            String docType,
            String title,
            String fileName,
            String contentType,
            long fileSize,
            String downloadUrl,
            Instant uploadedAt
    ) {
        public static DocumentResponse from(StudentDocument d) {
            return new DocumentResponse(
                    d.getId(), d.getStudentId(), d.getDocType(), d.getTitle(),
                    d.getFileName(), d.getContentType(), d.getFileSize(),
                    "/api/v1/students/" + d.getStudentId() + "/documents/" + d.getId() + "/download",
                    d.getCreatedAt()
            );
        }
    }

    public record ActivityResponse(
            Long id,
            Long studentId,
            String actionType,
            String description,
            String performedBy,
            Instant createdAt
    ) {
        public static ActivityResponse from(StudentActivityLog log) {
            return new ActivityResponse(
                    log.getId(), log.getStudentId(), log.getActionType(),
                    log.getDescription(), log.getPerformedBy(), log.getCreatedAt()
            );
        }
    }
}
