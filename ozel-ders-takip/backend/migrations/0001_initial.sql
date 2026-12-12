PRAGMA foreign_keys = ON;

-- Identity and access
CREATE TABLE IF NOT EXISTS users (
 id TEXT PRIMARY KEY, email TEXT NOT NULL UNIQUE COLLATE NOCASE,
 display_name TEXT NOT NULL, role TEXT NOT NULL CHECK(role IN ('teacher','student','parent')),
 password_salt TEXT NOT NULL, password_hash TEXT NOT NULL, phone TEXT,
 active INTEGER NOT NULL DEFAULT 1, avatar_file_id TEXT,
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS teacher_profiles (
 user_id TEXT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
 bio TEXT, specialties TEXT, school_name TEXT, logo_file_id TEXT, contact_preferences TEXT
);
CREATE TABLE IF NOT EXISTS student_profiles (
 user_id TEXT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
 grade_level INTEGER NOT NULL CHECK(grade_level BETWEEN 1 AND 12),
 academic_year TEXT NOT NULL, school_name TEXT, birth_year INTEGER, notes TEXT
);
CREATE TABLE IF NOT EXISTS guardian_student (
 guardian_user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 student_user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 relationship TEXT NOT NULL DEFAULT 'Veli', consent_status TEXT NOT NULL DEFAULT 'pending',
 linked_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY(guardian_user_id,student_user_id)
);
CREATE TABLE IF NOT EXISTS teacher_students (
 teacher_user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 student_user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 status TEXT NOT NULL DEFAULT 'active', start_date TEXT, end_date TEXT,
 private_notes TEXT, PRIMARY KEY(teacher_user_id,student_user_id)
);
CREATE TABLE IF NOT EXISTS subjects (id TEXT PRIMARY KEY,name TEXT NOT NULL UNIQUE);

-- Calendar, lessons and attendance
CREATE TABLE IF NOT EXISTS lesson_sessions (
 id TEXT PRIMARY KEY, teacher_id TEXT NOT NULL REFERENCES users(id),
 student_id TEXT NOT NULL REFERENCES users(id), subject_id TEXT NOT NULL REFERENCES subjects(id),
 title TEXT NOT NULL, starts_at TEXT NOT NULL, ends_at TEXT NOT NULL,
 delivery_mode TEXT NOT NULL DEFAULT 'in_person' CHECK(delivery_mode IN ('in_person','online')),
 location_or_link TEXT, status TEXT NOT NULL DEFAULT 'scheduled'
 CHECK(status IN ('scheduled','completed','cancelled','rescheduled','no_show')),
 cancellation_reason TEXT, lesson_notes TEXT, created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS attendance (
 id TEXT PRIMARY KEY, lesson_id TEXT NOT NULL REFERENCES lesson_sessions(id) ON DELETE CASCADE,
 student_id TEXT NOT NULL REFERENCES users(id), status TEXT NOT NULL CHECK(status IN ('present','absent','late','excused')),
 note TEXT, recorded_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, UNIQUE(lesson_id,student_id)
);
CREATE TABLE IF NOT EXISTS lesson_material_notes (
 id TEXT PRIMARY KEY, lesson_id TEXT NOT NULL REFERENCES lesson_sessions(id) ON DELETE CASCADE,
 teacher_id TEXT NOT NULL REFERENCES users(id), topic TEXT NOT NULL, note TEXT, created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Curriculum and planning
CREATE TABLE IF NOT EXISTS curriculum_outcomes (
 id TEXT PRIMARY KEY, grade_level INTEGER NOT NULL CHECK(grade_level BETWEEN 1 AND 12),
 subject_id TEXT NOT NULL REFERENCES subjects(id), unit TEXT NOT NULL, outcome_code TEXT,
 description TEXT NOT NULL, source TEXT NOT NULL DEFAULT 'MEB', source_url TEXT,
 academic_year TEXT NOT NULL, verified_at TEXT, UNIQUE(grade_level,subject_id,outcome_code,academic_year)
);
CREATE TABLE IF NOT EXISTS teacher_plans (
 id TEXT PRIMARY KEY, teacher_id TEXT NOT NULL REFERENCES users(id),
 student_id TEXT REFERENCES users(id), subject_id TEXT NOT NULL REFERENCES subjects(id),
 outcome_id TEXT REFERENCES curriculum_outcomes(id), topic TEXT NOT NULL, planned_week TEXT NOT NULL,
 status TEXT NOT NULL DEFAULT 'planned' CHECK(status IN ('planned','in_progress','completed','needs_review')),
 notes TEXT, created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS study_plans (
 id TEXT PRIMARY KEY, teacher_id TEXT NOT NULL REFERENCES users(id),
 student_id TEXT NOT NULL REFERENCES users(id), title TEXT NOT NULL, start_date TEXT NOT NULL,
 end_date TEXT, active INTEGER NOT NULL DEFAULT 1, created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS study_plan_items (
 id TEXT PRIMARY KEY, plan_id TEXT NOT NULL REFERENCES study_plans(id) ON DELETE CASCADE,
 subject_id TEXT NOT NULL REFERENCES subjects(id), topic TEXT NOT NULL, planned_date TEXT NOT NULL,
 target_minutes INTEGER DEFAULT 0, target_questions INTEGER DEFAULT 0, status TEXT NOT NULL DEFAULT 'pending',
 notes TEXT
);

-- Assignments, files, resources and marking
CREATE TABLE IF NOT EXISTS file_assets (
 id TEXT PRIMARY KEY, owner_id TEXT NOT NULL REFERENCES users(id), storage_key TEXT NOT NULL UNIQUE,
 file_name TEXT NOT NULL, mime_type TEXT NOT NULL, size_bytes INTEGER NOT NULL,
 checksum_sha256 TEXT, purpose TEXT NOT NULL CHECK(purpose IN ('assignment','submission','resource','profile','branding','exam')),
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS assignments (
 id TEXT PRIMARY KEY, teacher_id TEXT NOT NULL REFERENCES users(id), title TEXT NOT NULL,
 description TEXT, subject_id TEXT NOT NULL REFERENCES subjects(id), topic TEXT NOT NULL,
 due_at TEXT, status TEXT NOT NULL DEFAULT 'published' CHECK(status IN ('draft','published','archived')),
 allow_resubmission INTEGER NOT NULL DEFAULT 1, created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS assignment_recipients (
 assignment_id TEXT NOT NULL REFERENCES assignments(id) ON DELETE CASCADE,
 student_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE, PRIMARY KEY(assignment_id,student_id)
);
CREATE TABLE IF NOT EXISTS assignment_files (
 assignment_id TEXT NOT NULL REFERENCES assignments(id) ON DELETE CASCADE,
 file_id TEXT NOT NULL REFERENCES file_assets(id), PRIMARY KEY(assignment_id,file_id)
);
CREATE TABLE IF NOT EXISTS submissions (
 id TEXT PRIMARY KEY, assignment_id TEXT NOT NULL REFERENCES assignments(id),
 student_id TEXT NOT NULL REFERENCES users(id), file_id TEXT NOT NULL REFERENCES file_assets(id),
 submitted_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
 status TEXT NOT NULL DEFAULT 'submitted' CHECK(status IN ('submitted','reviewing','revision_requested','completed')),
 score REAL, teacher_feedback TEXT, reviewed_at TEXT, UNIQUE(assignment_id,student_id,file_id)
);
CREATE TABLE IF NOT EXISTS resources (
 id TEXT PRIMARY KEY, teacher_id TEXT NOT NULL REFERENCES users(id),
 subject_id TEXT NOT NULL REFERENCES subjects(id), topic TEXT NOT NULL,
 title TEXT NOT NULL, file_id TEXT NOT NULL REFERENCES file_assets(id),
 approval_status TEXT NOT NULL DEFAULT 'approved' CHECK(approval_status IN ('pending','approved','rejected')),
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Daily question tracking and exams
CREATE TABLE IF NOT EXISTS daily_question_logs (
 id TEXT PRIMARY KEY, student_id TEXT NOT NULL REFERENCES users(id), log_date TEXT NOT NULL,
 subject_id TEXT NOT NULL REFERENCES subjects(id), topic TEXT NOT NULL,
 target INTEGER NOT NULL DEFAULT 0 CHECK(target>=0), correct INTEGER NOT NULL DEFAULT 0 CHECK(correct>=0),
 wrong INTEGER NOT NULL DEFAULT 0 CHECK(wrong>=0), blank INTEGER NOT NULL DEFAULT 0 CHECK(blank>=0),
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CHECK(correct+wrong+blank>=0)
);
CREATE TABLE IF NOT EXISTS exams (
 id TEXT PRIMARY KEY, teacher_id TEXT NOT NULL REFERENCES users(id), title TEXT NOT NULL,
 exam_date TEXT NOT NULL, exam_type TEXT NOT NULL DEFAULT 'practice', max_score REAL,
 notes TEXT, created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS exam_results (
 id TEXT PRIMARY KEY, exam_id TEXT NOT NULL REFERENCES exams(id) ON DELETE CASCADE,
 student_id TEXT NOT NULL REFERENCES users(id), subject_id TEXT REFERENCES subjects(id),
 correct INTEGER NOT NULL DEFAULT 0, wrong INTEGER NOT NULL DEFAULT 0,
 blank INTEGER NOT NULL DEFAULT 0, score REAL, rank INTEGER, notes TEXT,
 UNIQUE(exam_id,student_id,subject_id)
);
CREATE TABLE IF NOT EXISTS topic_mastery (
 id TEXT PRIMARY KEY, student_id TEXT NOT NULL REFERENCES users(id),
 subject_id TEXT NOT NULL REFERENCES subjects(id), topic TEXT NOT NULL,
 mastery_percent REAL NOT NULL DEFAULT 0 CHECK(mastery_percent BETWEEN 0 AND 100),
 status TEXT NOT NULL DEFAULT 'in_progress', last_assessed_at TEXT,
 UNIQUE(student_id,subject_id,topic)
);

-- AI question generation: generated content is not published until teacher approval
CREATE TABLE IF NOT EXISTS question_sets (
 id TEXT PRIMARY KEY, teacher_id TEXT NOT NULL REFERENCES users(id),
 student_id TEXT REFERENCES users(id), subject_id TEXT NOT NULL REFERENCES subjects(id),
 topic TEXT NOT NULL, difficulty TEXT NOT NULL, source_resource_id TEXT REFERENCES resources(id),
 generated_by TEXT NOT NULL DEFAULT 'teacher', approval_status TEXT NOT NULL DEFAULT 'pending'
 CHECK(approval_status IN ('pending','approved','rejected')), created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS generated_questions (
 id TEXT PRIMARY KEY, question_set_id TEXT NOT NULL REFERENCES question_sets(id) ON DELETE CASCADE,
 question_text TEXT NOT NULL, choices_json TEXT, answer_key TEXT, explanation TEXT,
 source_reference TEXT, position INTEGER NOT NULL DEFAULT 0
);

-- Messaging, announcements and notifications
CREATE TABLE IF NOT EXISTS conversations (
 id TEXT PRIMARY KEY, teacher_id TEXT NOT NULL REFERENCES users(id), student_id TEXT REFERENCES users(id),
 parent_id TEXT REFERENCES users(id), created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS messages (
 id TEXT PRIMARY KEY, conversation_id TEXT NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
 sender_id TEXT NOT NULL REFERENCES users(id), body TEXT NOT NULL, attachment_file_id TEXT REFERENCES file_assets(id),
 sent_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, read_at TEXT
);
CREATE TABLE IF NOT EXISTS announcements (
 id TEXT PRIMARY KEY, teacher_id TEXT NOT NULL REFERENCES users(id),
 title TEXT NOT NULL, body TEXT NOT NULL, published_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS notifications (
 id TEXT PRIMARY KEY, user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 type TEXT NOT NULL, title TEXT NOT NULL, body TEXT NOT NULL, deep_link TEXT,
 scheduled_at TEXT, sent_at TEXT, read_at TEXT, created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Teacher preferences, consent and audit
CREATE TABLE IF NOT EXISTS teacher_settings (
 teacher_id TEXT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
 display_name TEXT, logo_file_id TEXT, profile_text TEXT, contact_phone TEXT,
 notification_preferences_json TEXT, timezone TEXT NOT NULL DEFAULT 'Europe/Istanbul'
);
CREATE TABLE IF NOT EXISTS consent_records (
 id TEXT PRIMARY KEY, guardian_id TEXT NOT NULL REFERENCES users(id),
 student_id TEXT NOT NULL REFERENCES users(id), consent_type TEXT NOT NULL,
 status TEXT NOT NULL CHECK(status IN ('granted','withdrawn','pending')),
 policy_version TEXT NOT NULL, recorded_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS audit_events (
 id TEXT PRIMARY KEY, actor_id TEXT REFERENCES users(id), action TEXT NOT NULL,
 target_type TEXT, target_id TEXT, metadata_json TEXT, created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_assignments_teacher ON assignments(teacher_id,created_at);
CREATE INDEX IF NOT EXISTS idx_recipient_student ON assignment_recipients(student_id);
CREATE INDEX IF NOT EXISTS idx_question_student_date ON daily_question_logs(student_id,log_date);
CREATE INDEX IF NOT EXISTS idx_plans_teacher_week ON teacher_plans(teacher_id,planned_week);
CREATE INDEX IF NOT EXISTS idx_lessons_teacher_start ON lesson_sessions(teacher_id,starts_at);
CREATE INDEX IF NOT EXISTS idx_lessons_student_start ON lesson_sessions(student_id,starts_at);
CREATE INDEX IF NOT EXISTS idx_messages_conversation ON messages(conversation_id,sent_at);
CREATE INDEX IF NOT EXISTS idx_notifications_user ON notifications(user_id,created_at);
CREATE INDEX IF NOT EXISTS idx_exam_results_student ON exam_results(student_id,exam_id);

INSERT OR IGNORE INTO subjects(id,name) VALUES
('tr','Türkçe'),('math','Matematik'),('science','Fen Bilimleri'),('social','Sosyal Bilgiler'),
('english','İngilizce'),('history','Tarih'),('geography','Coğrafya'),('physics','Fizik'),
('chemistry','Kimya'),('biology','Biyoloji'),('philosophy','Felsefe'),('religion','Din Kültürü ve Ahlak Bilgisi'),
('literature','Türk Dili ve Edebiyatı'),('geometry','Geometri');
