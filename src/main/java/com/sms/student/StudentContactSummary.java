package com.sms.student;

public record StudentContactSummary(
        Long studentId,
        String studentName,
        String relation,
        String guardianName,
        String phone,
        String whatsappNumber,
        String email,
        boolean whatsappConsent,
        boolean smsConsent,
        boolean emailConsent
) {}
