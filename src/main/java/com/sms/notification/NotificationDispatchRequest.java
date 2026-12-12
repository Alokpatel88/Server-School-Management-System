package com.sms.notification;

/**
 * Public DTO for other modules (e.g., fee reminders, session changes)
 * to enqueue deduplicated notifications via NotificationInternalApi.
 */
public record NotificationDispatchRequest(
        String dedupKey,
        Long studentId,
        String recipient,
        String channel,          // WHATSAPP, SMS, EMAIL, IN_APP
        String notificationType, // STUDENT_ABSENT, FEE_REMINDER, PAYMENT_CONFIRMATION, etc.
        String subject,
        String messageBody
) {}
