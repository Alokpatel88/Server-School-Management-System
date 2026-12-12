-- Phase 5: Discounts/Scholarships, Late Charges, Installments & Automated Fee Reminder Rules
ALTER TABLE fee_ledgers
    ADD COLUMN IF NOT EXISTS discount_amount NUMERIC(12,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN IF NOT EXISTS late_fee_amount NUMERIC(12,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN IF NOT EXISTS installment_no INT NOT NULL DEFAULT 1,
    ADD COLUMN IF NOT EXISTS discount_reason VARCHAR(200);

CREATE TABLE IF NOT EXISTS fee_reminder_rules (
    id BIGSERIAL PRIMARY KEY,
    rule_code VARCHAR(50) NOT NULL,
    offset_days INT NOT NULL, -- e.g. -3 (3 days before due), 0 (on due date), +3, +7 (overdue)
    channel VARCHAR(20) NOT NULL DEFAULT 'WHATSAPP', -- WHATSAPP, SMS, EMAIL, IN_APP
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_fee_reminder_rule_code
    ON fee_reminder_rules (LOWER(rule_code)) WHERE deleted = FALSE;

INSERT INTO fee_reminder_rules (rule_code, offset_days, channel, active)
VALUES
    ('BEFORE_3D', -3, 'WHATSAPP', TRUE),
    ('ON_DUE_DATE', 0, 'WHATSAPP', TRUE),
    ('OVERDUE_3D', 3, 'WHATSAPP', TRUE),
    ('OVERDUE_7D', 7, 'SMS', TRUE)
ON CONFLICT DO NOTHING;
