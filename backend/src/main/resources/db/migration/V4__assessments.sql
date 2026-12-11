CREATE TABLE quizzes (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    subject_id UUID NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    lecture_id UUID REFERENCES lectures(id) ON DELETE SET NULL,
    title VARCHAR(250) NOT NULL,
    mode VARCHAR(32) NOT NULL DEFAULT 'QUIZ',
    status VARCHAR(32) NOT NULL DEFAULT 'IN_PROGRESS',
    total_score DOUBLE PRECISION NOT NULL DEFAULT 0,
    max_score DOUBLE PRECISION NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ
);

CREATE INDEX idx_quizzes_student ON quizzes(student_id, created_at DESC);
CREATE INDEX idx_quizzes_subject ON quizzes(subject_id);

CREATE TABLE quiz_questions (
    id UUID PRIMARY KEY,
    quiz_id UUID NOT NULL REFERENCES quizzes(id) ON DELETE CASCADE,
    question_order INT NOT NULL,
    question_type VARCHAR(32) NOT NULL,
    question_text TEXT NOT NULL,
    options_json TEXT,
    correct_answer TEXT NOT NULL,
    marking_rubric TEXT,
    topic_tag VARCHAR(200),
    max_score DOUBLE PRECISION NOT NULL DEFAULT 1,
    student_answer TEXT,
    score DOUBLE PRECISION,
    is_correct BOOLEAN,
    ai_feedback TEXT
);

CREATE INDEX idx_quiz_questions_quiz ON quiz_questions(quiz_id, question_order ASC);
