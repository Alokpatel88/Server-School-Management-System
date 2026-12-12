package com.sms.notification.api.dto;

import com.sms.notification.domain.NotificationLog;
import com.sms.notification.domain.NotificationTemplate;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

public final class NotificationDto {
    private NotificationDto() {}

    public record TemplateRequest(
            @NotBlank String templateCode,
            @NotBlank String channel,
            String language,
            String subject,
            @NotBlank String bodyTemplate,
            Boolean active
    ) {}

    public record TemplateResponse(
            Long id,
            String templateCode,
            String channel,
            String language,
            String subject,
            String bodyTemplate,
            boolean active
    ) {
        public static TemplateResponse from(NotificationTemplate t) {
            return new TemplateResponse(
                    t.getId(), t.getTemplateCode(), t.getChannel(),
                    t.getLanguage(), t.getSubject(), t.getBodyTemplate(), t.isActive()
            );
        }
    }

    public record ManualSendRequest(
            Long studentId,
            @NotBlank String recipient,
            @NotBlank String channel,
            @NotBlank String notificationType,
            String subject,
            @NotBlank String messageBody
    ) {}

    public record LogResponse(
            Long id,
            String dedupKey,
            Long studentId,
            String recipient,
            String channel,
            String notificationType,
            String subject,
            String messageBody,
            String status,
            String providerResponse,
            int retryCount,
            Instant sentAt,
            Instant createdAt
    ) {
        public static LogResponse from(NotificationLog l) {
            return new LogResponse(
                    l.getId(), l.getDedupKey(), l.getStudentId(), l.getRecipient(),
                    l.getChannel(), l.getNotificationType(), l.getSubject(), l.getMessageBody(),
                    l.getStatus(), l.getProviderResponse(), l.getRetryCount(),
                    l.getSentAt(), l.getCreatedAt()
            );
        }
    }

    public record NotificationStatsResponse(
            long totalSent,
            long totalFailed,
            long totalSkippedUnconfigured,
            long totalPending
    ) {}
}
