CREATE INDEX idx_notices_published_at ON notices (published_at DESC) WHERE deleted = FALSE;
CREATE INDEX idx_students_class_status ON students (class_id, status) WHERE deleted = FALSE;
CREATE INDEX idx_fee_structures_year_class ON fee_structures (academic_year_id, class_id) WHERE deleted = FALSE;
CREATE INDEX idx_fee_ledgers_student_status ON fee_ledgers (student_id, status) WHERE deleted = FALSE;
CREATE INDEX idx_fee_ledgers_overdue_scan ON fee_ledgers (status, due_date) WHERE deleted = FALSE;
CREATE INDEX idx_payments_ledger_paid_at ON payments (ledger_id, paid_at DESC) WHERE deleted = FALSE;
CREATE INDEX idx_payments_student_id ON payments (student_id) WHERE deleted = FALSE;
