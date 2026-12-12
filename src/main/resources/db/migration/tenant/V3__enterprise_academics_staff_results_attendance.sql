-- 1. Enhance students with rich industry-standard Indian School ERP fields
ALTER TABLE students
    ADD COLUMN IF NOT EXISTS roll_number VARCHAR(30),
    ADD COLUMN IF NOT EXISTS gender VARCHAR(20),
    ADD COLUMN IF NOT EXISTS date_of_birth DATE,
    ADD COLUMN IF NOT EXISTS blood_group VARCHAR(10),
    ADD COLUMN IF NOT EXISTS category VARCHAR(30),
    ADD COLUMN IF NOT EXISTS aadhaar_last4 VARCHAR(4),
    ADD COLUMN IF NOT EXISTS address TEXT,
    ADD COLUMN IF NOT EXISTS city VARCHAR(100),
    ADD COLUMN IF NOT EXISTS state VARCHAR(100),
    ADD COLUMN IF NOT EXISTS pincode VARCHAR(20),
    ADD COLUMN IF NOT EXISTS father_name VARCHAR(150),
    ADD COLUMN IF NOT EXISTS mother_name VARCHAR(150),
    ADD COLUMN IF NOT EXISTS parent_email VARCHAR(150),
    ADD COLUMN IF NOT EXISTS emergency_contact VARCHAR(30),
    ADD COLUMN IF NOT EXISTS admission_date DATE DEFAULT CURRENT_DATE,
    ADD COLUMN IF NOT EXISTS leaving_date DATE,
    ADD COLUMN IF NOT EXISTS leaving_reason TEXT,
    ADD COLUMN IF NOT EXISTS tc_number VARCHAR(80),
    ADD COLUMN IF NOT EXISTS user_id BIGINT;

CREATE INDEX IF NOT EXISTS idx_students_class_section ON students (class_id, section) WHERE deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_students_status ON students (status) WHERE deleted = FALSE;

-- 2. Dynamic School Classes (Class 1..12, Nursery, etc.)
CREATE TABLE IF NOT EXISTS school_classes (
    id BIGSERIAL PRIMARY KEY,
    class_code VARCHAR(40) NOT NULL,
    display_name VARCHAR(100) NOT NULL,
    section VARCHAR(20) NOT NULL DEFAULT 'A',
    class_teacher_id BIGINT,
    room_number VARCHAR(30),
    max_capacity INT NOT NULL DEFAULT 40,
    academic_year_id BIGINT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_school_classes_code_sec
    ON school_classes (LOWER(class_code), UPPER(section)) WHERE deleted = FALSE;

-- 3. Class-wise Subjects (including default subject seeding)
CREATE TABLE IF NOT EXISTS subjects (
    id BIGSERIAL PRIMARY KEY,
    class_code VARCHAR(40) NOT NULL,
    subject_code VARCHAR(40) NOT NULL,
    name VARCHAR(120) NOT NULL,
    subject_type VARCHAR(30) NOT NULL DEFAULT 'THEORY',
    max_marks NUMERIC(6,2) NOT NULL DEFAULT 100.00,
    passing_marks NUMERIC(6,2) NOT NULL DEFAULT 33.00,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_subjects_class_code
    ON subjects (LOWER(class_code), LOWER(subject_code)) WHERE deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_subjects_class ON subjects (class_code) WHERE deleted = FALSE;

-- 4. Teachers & Staff Directory
CREATE TABLE IF NOT EXISTS teachers (
    id BIGSERIAL PRIMARY KEY,
    employee_code VARCHAR(50) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100),
    email VARCHAR(150) NOT NULL,
    phone VARCHAR(30),
    gender VARCHAR(20),
    date_of_birth DATE,
    qualification VARCHAR(150),
    designation VARCHAR(100) NOT NULL DEFAULT 'TEACHER',
    department VARCHAR(100),
    specialization VARCHAR(150),
    joining_date DATE NOT NULL DEFAULT CURRENT_DATE,
    leaving_date DATE,
    base_salary NUMERIC(12,2) NOT NULL DEFAULT 0.00,
    bank_account_no VARCHAR(50),
    ifsc_code VARCHAR(20),
    pan_number VARCHAR(20),
    address TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    user_id BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_teachers_emp_code ON teachers (LOWER(employee_code)) WHERE deleted = FALSE;
CREATE UNIQUE INDEX IF NOT EXISTS uk_teachers_email ON teachers (LOWER(email)) WHERE deleted = FALSE;

-- 5. Teacher Monthly Salary / Payroll Management
CREATE TABLE IF NOT EXISTS teacher_salaries (
    id BIGSERIAL PRIMARY KEY,
    teacher_id BIGINT NOT NULL REFERENCES teachers(id),
    salary_month INT NOT NULL CHECK (salary_month BETWEEN 1 AND 12),
    salary_year INT NOT NULL,
    basic_salary NUMERIC(12,2) NOT NULL DEFAULT 0.00,
    allowances NUMERIC(12,2) NOT NULL DEFAULT 0.00,
    bonus NUMERIC(12,2) NOT NULL DEFAULT 0.00,
    deductions NUMERIC(12,2) NOT NULL DEFAULT 0.00,
    net_salary NUMERIC(12,2) NOT NULL DEFAULT 0.00,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    payment_mode VARCHAR(30),
    transaction_ref VARCHAR(120),
    paid_at TIMESTAMPTZ,
    remarks TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_teacher_salary_period
    ON teacher_salaries (teacher_id, salary_month, salary_year) WHERE deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_teacher_salaries_period ON teacher_salaries (salary_year, salary_month) WHERE deleted = FALSE;

-- 6. Exams & Class Tests (CLASS_TEST, UNIT_TEST, QUARTERLY, HALF_YEARLY, PRE_BOARD, YEARLY)
CREATE TABLE IF NOT EXISTS exams (
    id BIGSERIAL PRIMARY KEY,
    academic_year_id BIGINT NOT NULL,
    class_code VARCHAR(40) NOT NULL,
    name VARCHAR(150) NOT NULL,
    exam_type VARCHAR(30) NOT NULL,
    start_date DATE,
    end_date DATE,
    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',
    remarks TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE INDEX IF NOT EXISTS idx_exams_ay_class ON exams (academic_year_id, class_code) WHERE deleted = FALSE;

-- 7. Student Marks / Exam Results
CREATE TABLE IF NOT EXISTS student_marks (
    id BIGSERIAL PRIMARY KEY,
    exam_id BIGINT NOT NULL REFERENCES exams(id),
    student_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL REFERENCES subjects(id),
    marks_obtained NUMERIC(6,2) NOT NULL DEFAULT 0.00,
    max_marks NUMERIC(6,2) NOT NULL DEFAULT 100.00,
    absent BOOLEAN NOT NULL DEFAULT FALSE,
    grade VARCHAR(10),
    remarks VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_student_marks_unique
    ON student_marks (exam_id, student_id, subject_id) WHERE deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_student_marks_student ON student_marks (student_id) WHERE deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_student_marks_exam ON student_marks (exam_id) WHERE deleted = FALSE;

-- 8. Daily Student Attendance
CREATE TABLE IF NOT EXISTS student_attendance (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL,
    class_code VARCHAR(40) NOT NULL,
    section VARCHAR(20),
    attendance_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PRESENT',
    remarks VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_student_attendance_day
    ON student_attendance (student_id, attendance_date) WHERE deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_student_attendance_class_date
    ON student_attendance (class_code, attendance_date) WHERE deleted = FALSE;
