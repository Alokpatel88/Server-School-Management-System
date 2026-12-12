-- Phase 2: Student Photo, Batch, Multiple Parent Contacts, Documents & Activity History
ALTER TABLE students
    ADD COLUMN IF NOT EXISTS photo_storage_key VARCHAR(500),
    ADD COLUMN IF NOT EXISTS photo_content_type VARCHAR(100),
    ADD COLUMN IF NOT EXISTS batch_name VARCHAR(60);

CREATE INDEX IF NOT EXISTS idx_students_batch ON students (batch_name) WHERE deleted = FALSE;

CREATE TABLE IF NOT EXISTS student_contacts (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES students(id),
    relation VARCHAR(40) NOT NULL,
    name VARCHAR(150) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    whatsapp_number VARCHAR(30),
    email VARCHAR(150),
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    whatsapp_consent BOOLEAN NOT NULL DEFAULT TRUE,
    sms_consent BOOLEAN NOT NULL DEFAULT TRUE,
    email_consent BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE INDEX IF NOT EXISTS idx_student_contacts_student ON student_contacts (student_id) WHERE deleted = FALSE;

CREATE TABLE IF NOT EXISTS student_documents (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES students(id),
    doc_type VARCHAR(50) NOT NULL,
    title VARCHAR(150) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    storage_key VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE INDEX IF NOT EXISTS idx_student_documents_student ON student_documents (student_id) WHERE deleted = FALSE;

CREATE TABLE IF NOT EXISTS student_activity_logs (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES students(id),
    action_type VARCHAR(50) NOT NULL,
    description TEXT NOT NULL,
    performed_by VARCHAR(120),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_student_activity_student ON student_activity_logs (student_id, created_at DESC);
