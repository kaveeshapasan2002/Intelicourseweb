CREATE TABLE student_topic_mastery (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    subject_id UUID NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    lecture_id UUID REFERENCES lectures(id) ON DELETE SET NULL,
    topic_name VARCHAR(200) NOT NULL,
    mastery_score DOUBLE PRECISION NOT NULL DEFAULT 50.0,
    sessions_count INT NOT NULL DEFAULT 0,
    quiz_attempts INT NOT NULL DEFAULT 0,
    correct_count INT NOT NULL DEFAULT 0,
    last_practiced_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_student_subject_topic UNIQUE (student_id, subject_id, topic_name)
);

CREATE INDEX idx_mastery_student ON student_topic_mastery(student_id);

CREATE TABLE learning_activity_logs (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    subject_id UUID NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    lecture_id UUID REFERENCES lectures(id) ON DELETE SET NULL,
    activity_type VARCHAR(40) NOT NULL,
    topic_name VARCHAR(200),
    score_percentage DOUBLE PRECISION,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_activity_student ON learning_activity_logs(student_id, created_at DESC);
