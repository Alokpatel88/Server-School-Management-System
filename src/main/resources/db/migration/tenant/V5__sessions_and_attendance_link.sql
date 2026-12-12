-- Phase 3: Session & Class Scheduling Management + Session-wise Attendance Link
CREATE TABLE IF NOT EXISTS class_sessions (
    id BIGSERIAL PRIMARY KEY,
    academic_year_id BIGINT,
    class_code VARCHAR(40) NOT NULL,
    section VARCHAR(20),
    batch_name VARCHAR(60),
    subject_id BIGINT,
    teacher_id BIGINT NOT NULL,
    classroom VARCHAR(60),
    session_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',
    rescheduled_from_id BIGINT REFERENCES class_sessions(id),
    cancellation_reason TEXT,
    remarks TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_session_time_valid CHECK (end_time > start_time)
);

CREATE INDEX IF NOT EXISTS idx_sessions_teacher_date
    ON class_sessions (teacher_id, session_date) WHERE deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_sessions_class_date
    ON class_sessions (class_code, session_date) WHERE deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_sessions_room_date
    ON class_sessions (classroom, session_date) WHERE deleted = FALSE;

-- Link daily/session attendance to class_sessions
ALTER TABLE student_attendance
    ADD COLUMN IF NOT EXISTS session_id BIGINT REFERENCES class_sessions(id);

CREATE INDEX IF NOT EXISTS idx_student_attendance_session
    ON student_attendance (session_id) WHERE deleted = FALSE;
