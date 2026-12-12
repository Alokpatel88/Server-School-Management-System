-- Phase 6: Centralized Notification System (Templates, Outbox Logs, Deduplication, Retry)
CREATE TABLE IF NOT EXISTS notification_templates (
    id BIGSERIAL PRIMARY KEY,
    template_code VARCHAR(60) NOT NULL,
    channel VARCHAR(20) NOT NULL, -- WHATSAPP, SMS, EMAIL, IN_APP
    language VARCHAR(10) NOT NULL DEFAULT 'EN', -- EN, HI
    subject VARCHAR(200),
    body_template TEXT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_notif_template_code_chan_lang
    ON notification_templates (LOWER(template_code), UPPER(channel), UPPER(language))
    WHERE deleted = FALSE;

CREATE TABLE IF NOT EXISTS notification_logs (
    id BIGSERIAL PRIMARY KEY,
    dedup_key VARCHAR(160) NOT NULL,
    student_id BIGINT,
    recipient VARCHAR(150) NOT NULL,
    channel VARCHAR(20) NOT NULL,
    notification_type VARCHAR(50) NOT NULL,
    subject VARCHAR(200),
    message_body TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING', -- PENDING, SENT, FAILED, SKIPPED_UNCONFIGURED, SKIPPED_NO_CONSENT
    provider_response TEXT,
    retry_count INT NOT NULL DEFAULT 0,
    next_retry_at TIMESTAMPTZ,
    sent_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_notification_logs_dedup
    ON notification_logs (dedup_key) WHERE deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_notification_logs_status_retry
    ON notification_logs (status, next_retry_at) WHERE deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_notification_logs_student
    ON notification_logs (student_id, created_at DESC) WHERE deleted = FALSE;

-- Seed default English & Hindi templates
INSERT INTO notification_templates (template_code, channel, language, subject, body_template)
VALUES
    ('STUDENT_ABSENT', 'WHATSAPP', 'EN', 'Attendance Alert',
     'Dear {{guardianName}}, your ward {{studentName}} (Class {{classCode}}) was marked ABSENT on {{date}}. Please contact the school if this was unplanned.'),
    ('STUDENT_ABSENT', 'SMS', 'EN', 'Attendance Alert',
     'Dear {{guardianName}}, {{studentName}} (Class {{classCode}}) was marked ABSENT on {{date}}. - School ERP'),
    ('STUDENT_ABSENT', 'IN_APP', 'EN', 'Attendance Alert',
     '{{studentName}} (Class {{classCode}}) was marked ABSENT on {{date}}.'),
    ('FEE_REMINDER', 'WHATSAPP', 'EN', 'Fee Due Reminder',
     'Dear {{guardianName}}, a fee payment of INR {{amount}} for {{studentName}} is due on {{dueDate}}. Please pay on time to avoid late charges.'),
    ('PAYMENT_CONFIRMATION', 'WHATSAPP', 'EN', 'Payment Receipt',
     'Dear {{guardianName}}, we have received INR {{amount}} for {{studentName}} (Ref: {{ref}}). Thank you!')
ON CONFLICT DO NOTHING;
