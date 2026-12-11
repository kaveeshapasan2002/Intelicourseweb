import React, { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Award, CheckCircle2, ClipboardCheck, Sparkles, XCircle } from 'lucide-react';
import { academicsApi, quizApi } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import type { LearningMode, Lecture, Quiz, Subject } from '../../types';

export const QuizPage: React.FC = () => {
  const { user } = useAuth();
  const [searchParams] = useSearchParams();

  const [subjects, setSubjects] = useState<Subject[]>([]);
  const [lectures, setLectures] = useState<Lecture[]>([]);
  const [quizzes, setQuizzes] = useState<Quiz[]>([]);
  const [activeQuiz, setActiveQuiz] = useState<Quiz | null>(null);

  const [subjectId, setSubjectId] = useState(searchParams.get('subjectId') || '');
  const [lectureId, setLectureId] = useState(searchParams.get('lectureId') || '');
  const [mode, setMode] = useState<LearningMode>('QUIZ');
  const [topic, setTopic] = useState('');
  const [mcqCount, setMcqCount] = useState(3);
  const [structuredCount, setStructuredCount] = useState(1);

  const [answers, setAnswers] = useState<Record<string, string>>({});
  const [generating, setGenerating] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const fetchSubs = user?.role === 'STUDENT' ? academicsApi.listMySubjects() : academicsApi.listSubjects();
    Promise.all([fetchSubs.catch(() => []), quizApi.listMyQuizzes().catch(() => [])]).then(([subs, qs]) => {
      setSubjects(subs);
      setQuizzes(qs);
      if (!subjectId && subs.length > 0) setSubjectId(subs[0].id);
    });
  }, [user]);

  useEffect(() => {
    if (!subjectId) {
      setLectures([]);
      return;
    }
    academicsApi.listLectures(subjectId).then(setLectures).catch(() => setLectures([]));
  }, [subjectId]);

  const handleGenerate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!subjectId) return;
    setError(null);
    setGenerating(true);
    try {
      const quiz = await quizApi.generate({
        subjectId,
        lectureId: lectureId || undefined,
        mode,
        topic: topic.trim() || undefined,
        mcqCount,
        structuredCount,
      });
      setActiveQuiz(quiz);
      setQuizzes((prev) => [quiz, ...prev]);
      setAnswers({});
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to generate quiz');
    } finally {
      setGenerating(false);
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeQuiz) return;
    setError(null);
    setSubmitting(true);
    try {
      const payload = activeQuiz.questions.map((q) => ({
        questionId: q.id,
        answer: answers[q.id] || '',
      }));
      const graded = await quizApi.submitQuiz(activeQuiz.id, payload);
      setActiveQuiz(graded);
      setQuizzes((prev) => prev.map((q) => (q.id === graded.id ? graded : q)));
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to evaluate answers');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Quizzes &amp; Exam Preparation Engine</h1>
        <p className="text-sm text-slate-500 mt-1">
          Generate university-level MCQs and structured questions directly from your course materials with AI rubric grading.
        </p>
      </div>

      {error && (
        <div className="rounded-xl bg-red-50 border border-red-200 p-3.5 text-sm text-red-700">{error}</div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Left: Generator & History */}
        <div className="lg:col-span-4 space-y-5">
          <form onSubmit={handleGenerate} className="rounded-xl border border-slate-200 bg-white p-5 space-y-4">
            <h2 className="text-sm font-semibold text-slate-900 flex items-center gap-2">
              <Sparkles className="h-4 w-4 text-indigo-600" />
              Generate New Assessment
            </h2>

            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">Subject</label>
              <select
                required
                value={subjectId}
                onChange={(e) => {
                  setSubjectId(e.target.value);
                  setLectureId('');
                }}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
              >
                <option value="">Select subject...</option>
                {subjects.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.code} — {s.name}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">Lecture (Optional)</label>
              <select
                value={lectureId}
                onChange={(e) => setLectureId(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
              >
                <option value="">Entire Subject</option>
                {lectures.map((l) => (
                  <option key={l.id} value={l.id}>
                    Lecture {l.lectureNumber}: {l.title}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">Assessment Style</label>
              <select
                value={mode}
                onChange={(e) => setMode(e.target.value as LearningMode)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
              >
                <option value="QUIZ">Standard Conceptual Quiz</option>
                <option value="EXAM_PREP">University Exam Preparation</option>
                <option value="REVISION">Quick Revision Check</option>
              </select>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">MCQs (0–10)</label>
                <input
                  type="number"
                  min={0}
                  max={10}
                  value={mcqCount}
                  onChange={(e) => setMcqCount(Number(e.target.value))}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">Structured (0–5)</label>
                <input
                  type="number"
                  min={0}
                  max={5}
                  value={structuredCount}
                  onChange={(e) => setStructuredCount(Number(e.target.value))}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">Topic Focus (Optional)</label>
              <input
                type="text"
                value={topic}
                onChange={(e) => setTopic(e.target.value)}
                placeholder="e.g., AVL Tree Rotations"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>

            <button
              type="submit"
              disabled={generating || !subjectId || mcqCount + structuredCount === 0}
              className="w-full rounded-lg bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60 cursor-pointer"
            >
              {generating ? 'Generating Grounded Questions...' : 'Generate Quiz'}
            </button>
          </form>

          {/* Past Quizzes */}
          <div className="rounded-xl border border-slate-200 bg-white p-5">
            <h2 className="text-sm font-semibold text-slate-900 mb-3">Recent Assessments</h2>
            {quizzes.length === 0 ? (
              <p className="text-xs text-slate-500">No quizzes taken yet.</p>
            ) : (
              <div className="space-y-2 max-h-80 overflow-y-auto">
                {quizzes.map((q) => (
                  <button
                    key={q.id}
                    onClick={async () => {
                      const full = await quizApi.getQuiz(q.id);
                      setActiveQuiz(full);
                      setAnswers({});
                    }}
                    className={`w-full text-left rounded-lg border p-3 text-xs cursor-pointer ${
                      activeQuiz?.id === q.id
                        ? 'border-indigo-500 bg-indigo-50/60'
                        : 'border-slate-200 hover:bg-slate-50'
                    }`}
                  >
                    <div className="flex items-center justify-between font-semibold text-slate-800">
                      <span>{q.subjectCode}</span>
                      <span
                        className={
                          q.status === 'SUBMITTED' ? 'text-emerald-600' : 'text-amber-600'
                        }
                      >
                        {q.status === 'SUBMITTED' ? `${Math.round(q.percentage)}%` : 'In Progress'}
                      </span>
                    </div>
                    <div className="text-slate-600 mt-0.5 line-clamp-1">{q.title}</div>
                  </button>
                ))}
              </div>
            )}
          </div>
        </div>

        {/* Right: Active Quiz Runner & Feedback */}
        <div className="lg:col-span-8">
          {!activeQuiz ? (
            <div className="rounded-xl border border-dashed border-slate-300 bg-white p-14 text-center">
              <ClipboardCheck className="h-10 w-10 text-slate-300 mx-auto mb-3" />
              <p className="text-sm font-medium text-slate-700">
                Generate a new quiz or select a previous assessment to view results
              </p>
            </div>
          ) : (
            <form onSubmit={handleSubmit} className="rounded-xl border border-slate-200 bg-white p-6 space-y-6">
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-4">
                <div>
                  <span className="text-xs font-semibold text-indigo-600">
                    {activeQuiz.subjectCode} • {activeQuiz.mode}
                  </span>
                  <h2 className="text-lg font-bold text-slate-900 mt-0.5">{activeQuiz.title}</h2>
                </div>
                {activeQuiz.status === 'SUBMITTED' && (
                  <div className="flex items-center gap-2 rounded-xl bg-emerald-50 border border-emerald-200 px-4 py-2">
                    <Award className="h-5 w-5 text-emerald-600" />
                    <div>
                      <div className="text-sm font-bold text-emerald-800">
                        {activeQuiz.totalScore} / {activeQuiz.maxScore} ({Math.round(activeQuiz.percentage)}%)
                      </div>
                      <div className="text-[11px] text-emerald-600">Graded &amp; Logged to Progress</div>
                    </div>
                  </div>
                )}
              </div>

              <div className="space-y-5">
                {activeQuiz.questions.map((q) => {
                  const submitted = activeQuiz.status === 'SUBMITTED';
                  return (
                    <div key={q.id} className="rounded-xl border border-slate-200 p-4 space-y-3">
                      <div className="flex items-start justify-between gap-3">
                        <div className="text-sm font-semibold text-slate-900">
                          Q{q.questionOrder}. {q.questionText}
                        </div>
                        <span className="rounded bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-600 shrink-0">
                          {q.questionType} • {q.maxScore} pts
                        </span>
                      </div>

                      {q.questionType === 'MCQ' ? (
                        <div className="space-y-2">
                          {q.options.map((opt, idx) => {
                            const letter = String.fromCharCode(65 + idx);
                            const checked = submitted
                              ? q.studentAnswer === opt || q.studentAnswer === letter
                              : answers[q.id] === opt;
                            return (
                              <label
                                key={idx}
                                className={`flex items-center gap-2.5 rounded-lg border px-3.5 py-2.5 text-sm cursor-pointer ${
                                  checked
                                    ? 'border-indigo-500 bg-indigo-50/70'
                                    : 'border-slate-200 hover:bg-slate-50'
                                }`}
                              >
                                <input
                                  type="radio"
                                  name={q.id}
                                  disabled={submitted}
                                  checked={checked}
                                  onChange={() => setAnswers((prev) => ({ ...prev, [q.id]: opt }))}
                                />
                                <span>{opt}</span>
                              </label>
                            );
                          })}
                        </div>
                      ) : (
                        <textarea
                          rows={4}
                          disabled={submitted}
                          value={submitted ? q.studentAnswer || '' : answers[q.id] || ''}
                          onChange={(e) => setAnswers((prev) => ({ ...prev, [q.id]: e.target.value }))}
                          placeholder="Write your structured university-style answer explaining key reasoning and steps..."
                          className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm focus:border-indigo-500 focus:outline-none"
                        />
                      )}

                      {submitted && (
                        <div
                          className={`rounded-lg border p-3.5 text-xs space-y-1.5 ${
                            q.isCorrect
                              ? 'bg-emerald-50 border-emerald-200 text-emerald-900'
                              : 'bg-amber-50 border-amber-200 text-amber-900'
                          }`}
                        >
                          <div className="flex items-center justify-between font-semibold">
                            <span className="inline-flex items-center gap-1.5">
                              {q.isCorrect ? (
                                <CheckCircle2 className="h-4 w-4 text-emerald-600" />
                              ) : (
                                <XCircle className="h-4 w-4 text-amber-600" />
                              )}
                              Score: {q.score} / {q.maxScore}
                            </span>
                            {q.topicTag && <span className="opacity-75">Topic: {q.topicTag}</span>}
                          </div>
                          {q.correctAnswer && (
                            <div>
                              <strong>Model Answer:</strong> {q.correctAnswer}
                            </div>
                          )}
                          {q.aiFeedback && (
                            <div>
                              <strong>Teacher Feedback:</strong> {q.aiFeedback}
                            </div>
                          )}
                        </div>
                      )}
                    </div>
                  );
                })}
              </div>

              {activeQuiz.status === 'IN_PROGRESS' && (
                <button
                  type="submit"
                  disabled={submitting}
                  className="w-full rounded-xl bg-indigo-600 px-5 py-3 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60 cursor-pointer"
                >
                  {submitting ? 'Evaluating Answers with AI Marking Rubric...' : 'Submit Quiz for Grading'}
                </button>
              )}
            </form>
          )}
        </div>
      </div>
    </div>
  );
};
