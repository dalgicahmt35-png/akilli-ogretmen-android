PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS users (
  id TEXT PRIMARY KEY,
  email TEXT NOT NULL UNIQUE COLLATE NOCASE,
  display_name TEXT NOT NULL,
  role TEXT NOT NULL CHECK(role IN ('teacher','student','parent')),
  password_salt TEXT NOT NULL,
  password_hash TEXT NOT NULL,
  active INTEGER NOT NULL DEFAULT 1,
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS student_profiles (
  user_id TEXT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
  grade_level INTEGER NOT NULL CHECK(grade_level BETWEEN 1 AND 12),
  academic_year TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS guardian_student (
  guardian_user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  student_user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  relationship TEXT NOT NULL DEFAULT 'Veli',
  PRIMARY KEY(guardian_user_id, student_user_id)
);

CREATE TABLE IF NOT EXISTS teacher_students (
  teacher_user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  student_user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  PRIMARY KEY(teacher_user_id, student_user_id)
);

CREATE TABLE IF NOT EXISTS subjects (
  id TEXT PRIMARY KEY,
  name TEXT NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS curriculum_outcomes (
  id TEXT PRIMARY KEY,
  grade_level INTEGER NOT NULL CHECK(grade_level BETWEEN 1 AND 12),
  subject_id TEXT NOT NULL REFERENCES subjects(id),
  unit TEXT NOT NULL,
  outcome_code TEXT,
  description TEXT NOT NULL,
  source TEXT NOT NULL DEFAULT 'MEB',
  academic_year TEXT NOT NULL,
  UNIQUE(grade_level, subject_id, outcome_code, academic_year)
);

CREATE TABLE IF NOT EXISTS teacher_plans (
  id TEXT PRIMARY KEY,
  teacher_id TEXT NOT NULL REFERENCES users(id),
  student_id TEXT REFERENCES users(id),
  subject_id TEXT NOT NULL REFERENCES subjects(id),
  outcome_id TEXT REFERENCES curriculum_outcomes(id),
  topic TEXT NOT NULL,
  planned_week TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'planned' CHECK(status IN ('planned','in_progress','completed','needs_review')),
  notes TEXT,
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS assignments (
  id TEXT PRIMARY KEY,
  teacher_id TEXT NOT NULL REFERENCES users(id),
  title TEXT NOT NULL,
  description TEXT,
  subject_id TEXT NOT NULL REFERENCES subjects(id),
  topic TEXT NOT NULL,
  due_at TEXT,
  status TEXT NOT NULL DEFAULT 'published' CHECK(status IN ('draft','published','archived')),
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS assignment_recipients (
  assignment_id TEXT NOT NULL REFERENCES assignments(id) ON DELETE CASCADE,
  student_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  PRIMARY KEY(assignment_id, student_id)
);

CREATE TABLE IF NOT EXISTS file_assets (
  id TEXT PRIMARY KEY,
  owner_id TEXT NOT NULL REFERENCES users(id),
  storage_key TEXT NOT NULL UNIQUE,
  file_name TEXT NOT NULL,
  mime_type TEXT NOT NULL,
  size_bytes INTEGER NOT NULL,
  purpose TEXT NOT NULL CHECK(purpose IN ('assignment','submission','resource')),
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS assignment_files (
  assignment_id TEXT NOT NULL REFERENCES assignments(id) ON DELETE CASCADE,
  file_id TEXT NOT NULL REFERENCES file_assets(id),
  PRIMARY KEY(assignment_id, file_id)
);

CREATE TABLE IF NOT EXISTS submissions (
  id TEXT PRIMARY KEY,
  assignment_id TEXT NOT NULL REFERENCES assignments(id),
  student_id TEXT NOT NULL REFERENCES users(id),
  file_id TEXT NOT NULL REFERENCES file_assets(id),
  submitted_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
  status TEXT NOT NULL DEFAULT 'submitted' CHECK(status IN ('submitted','reviewing','revision_requested','completed')),
  teacher_feedback TEXT,
  UNIQUE(assignment_id, student_id, file_id)
);

CREATE TABLE IF NOT EXISTS daily_question_logs (
  id TEXT PRIMARY KEY,
  student_id TEXT NOT NULL REFERENCES users(id),
  log_date TEXT NOT NULL,
  subject_id TEXT NOT NULL REFERENCES subjects(id),
  topic TEXT NOT NULL,
  target INTEGER NOT NULL DEFAULT 0 CHECK(target >= 0),
  correct INTEGER NOT NULL DEFAULT 0 CHECK(correct >= 0),
  wrong INTEGER NOT NULL DEFAULT 0 CHECK(wrong >= 0),
  blank INTEGER NOT NULL DEFAULT 0 CHECK(blank >= 0),
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS resources (
  id TEXT PRIMARY KEY,
  teacher_id TEXT NOT NULL REFERENCES users(id),
  subject_id TEXT NOT NULL REFERENCES subjects(id),
  topic TEXT NOT NULL,
  file_id TEXT NOT NULL REFERENCES file_assets(id),
  approval_status TEXT NOT NULL DEFAULT 'approved' CHECK(approval_status IN ('pending','approved','rejected')),
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_assignments_teacher ON assignments(teacher_id, created_at);
CREATE INDEX IF NOT EXISTS idx_recipient_student ON assignment_recipients(student_id);
CREATE INDEX IF NOT EXISTS idx_question_student_date ON daily_question_logs(student_id, log_date);
CREATE INDEX IF NOT EXISTS idx_plans_teacher_week ON teacher_plans(teacher_id, planned_week);
