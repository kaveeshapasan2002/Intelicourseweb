import React, { useEffect, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import {
  BookOpen,
  Brain,
  CheckCircle2,
  MessageSquarePlus,
  Send,
  Sparkles,
  User,
} from 'lucide-react';
import { academicsApi, teachingApi } from '../../api/client';
import { CitationPanel } from '../../components/CitationPanel';
import { useAuth } from '../../context/AuthContext';
import type {
  ChatMessage,
  LearningMode,
  Lecture,
  SessionDetail,
  Subject,
  TeachingSession,
} from '../../types';

const MODES: Array<{ value: LearningMode; label: string; desc: string }> = [
  { value: 'LEARN', label: 'Learn', desc: 'Step-by-step foundational teaching' },
  { value: 'EXPLAIN', label: 'Explain', desc: 'Clear analogies for difficult topics' },
  { value: 'PRACTICE', label: 'Practice', desc: 'Guided exercises & problem solving' },
  { value: 'QUIZ', label: 'Quiz', desc: 'Interactive mini-questions' },
  { value: 'REVISION', label: 'Revision', desc: 'High-yield summaries & recall' },
  { value: 'EXAM_PREP', label: 'Exam Prep', desc: 'University exam-style coaching' },
];

const QUICK_PROMPTS = [
  'Explain this with a real-world analogy',
  'Give me a step-by-step worked example',
  'Test my understanding with a question',
  'Summarize the key exam takeaways',
];

export const TeachingChatPage: React.FC = () => {
  const { user } = useAuth();
  const [searchParams] = useSearchParams();

  const [subjects, setSubjects] = useState<Subject[]>([]);
  const [lectures, setLectures] = useState<Lecture[]>([]);
  const [sessions, setSessions] = useState<TeachingSession[]>([]);
  const [activeDetail, setActiveDetail] = useState<SessionDetail | null>(null);

  // New session form
  const [showNewModal, setShowNewModal] = useState(false);
  const [subjectId, setSubjectId] = useState(searchParams.get('subjectId') || '');
  const [lectureId, setLectureId] = useState(searchParams.get('lectureId') || '');
  const [learningMode, setLearningMode] = useState<LearningMode>(
    (searchParams.get('mode') as LearningMode) || 'LEARN'
  );
  const [topic, setTopic] = useState(searchParams.get('topic') || '');

  // Chat composer
  const [input, setInput] = useState('');
  const [sending, setSending] = useState(false);
  const [starting, setStarting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const bottomRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const fetchSubs = user?.role === 'STUDENT' ? academicsApi.listMySubjects() : academicsApi.listSubjects();
    Promise.all([fetchSubs.catch(() => []), teachingApi.listSessions().catch(() => [])]).then(([subs, sess]) => {
      setSubjects(subs);
      setSessions(sess);
      const initialSub = searchParams.get('subjectId') || subs[0]?.id || '';
      setSubjectId(initialSub);

      if (searchParams.get('subjectId')) {
        setShowNewModal(true);
      } else if (sess.length > 0) {
        loadSession(sess[0].id);
      } else {
        setShowNewModal(true);
      }
    });
  }, [user]);

  useEffect(() => {
    if (!subjectId) {
      setLectures([]);
      return;
    }
    academicsApi
      .listLectures(subjectId)
      .then((list) => setLectures(list))
      .catch(() => setLectures([]));
  }, [subjectId]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [activeDetail?.messages]);

  const loadSession = async (id: string) => {
    setError(null);
    try {
      const detail = await teachingApi.getSession(id);
      setActiveDetail(detail);
      setShowNewModal(false);
    } catch (err: any) {
      setError(err.response?.data?.message || 'Could not load teaching session');
    }
  };

  const handleStartSession = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!subjectId) return;
    setError(null);
    setStarting(true);
    try {
      const detail = await teachingApi.startSession({
        subjectId,
        lectureId: lectureId || undefined,
        learningMode,
        topic: topic.trim() || undefined,
      });
      setActiveDetail(detail);
      setSessions((prev) => [detail.session, ...prev]);
      setShowNewModal(false);
      setTopic('');
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to start session');
    } finally {
      setStarting(false);
    }
  };

  const handleSend = async (customText?: string) => {
    if (!activeDetail || sending) return;
    const text = (customText ?? input).trim();
    if (!text) return;

    setInput('');
    setError(null);
    setSending(true);

    const optimisticStudent: ChatMessage = {
      id: `temp-${Date.now()}`,
      sender: 'STUDENT',
      content: text,
      citations: [],
      groundedInMaterials: false,
      createdAt: new Date().toISOString(),
    };
    setActiveDetail((prev) =>
      prev ? { ...prev, messages: [...prev.messages, optimisticStudent] } : prev
    );

    try {
      const turn = await teachingApi.sendMessage(activeDetail.session.id, text);
      setActiveDetail((prev) => {
        if (!prev) return prev;
        const withoutTemp = prev.messages.filter((m) => m.id !== optimisticStudent.id);
        return {
          ...prev,
          messages: [...withoutTemp, turn.studentMessage, turn.aiMessage],
        };
      });
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to get AI Teacher response');
      setActiveDetail((prev) =>
        prev ? { ...prev, messages: prev.messages.filter((m) => m.id !== optimisticStudent.id) } : prev
      );
    } finally {
      setSending(false);
    }
  };

  const handleModeSwitch = async (mode: LearningMode) => {
    if (!activeDetail || activeDetail.session.learningMode === mode) return;
    const updated = await teachingApi.changeMode(activeDetail.session.id, mode);
    setActiveDetail((prev) => (prev ? { ...prev, session: updated } : prev));
    setSessions((prev) => prev.map((s) => (s.id === updated.id ? updated : s)));
  };

  const handleComplete = async () => {
    if (!activeDetail) return;
    const updated = await teachingApi.completeSession(activeDetail.session.id);
    setActiveDetail((prev) => (prev ? { ...prev, session: updated } : prev));
    setSessions((prev) => prev.map((s) => (s.id === updated.id ? updated : s)));
  };

  return (
    <div className="h-[calc(100vh-4rem)] flex gap-5">
      {/* Sessions Sidebar */}
      <div className="w-72 shrink-0 rounded-2xl border border-slate-200 bg-white flex flex-col overflow-hidden">
        <div className="p-4 border-b border-slate-100">
          <button
            onClick={() => setShowNewModal(true)}
            className="w-full flex items-center justify-center gap-2 rounded-xl bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 cursor-pointer"
          >
            <MessageSquarePlus className="h-4 w-4" />
            New Teaching Session
          </button>
        </div>

        <div className="flex-1 overflow-y-auto p-2.5 space-y-1.5">
          {sessions.length === 0 ? (
            <p className="text-xs text-slate-500 text-center py-8 px-3">
              No teaching sessions yet. Start your first session to learn interactively.
            </p>
          ) : (
            sessions.map((s) => {
              const selected = !showNewModal && activeDetail?.session.id === s.id;
              return (
                <button
                  key={s.id}
                  onClick={() => loadSession(s.id)}
                  className={`w-full text-left rounded-xl p-3 transition-colors cursor-pointer ${
                    selected
                      ? 'bg-indigo-50 border border-indigo-200'
                      : 'hover:bg-slate-50 border border-transparent'
                  }`}
                >
                  <div className="flex items-center justify-between gap-1">
                    <span className="text-[11px] font-semibold text-indigo-600">{s.subjectCode}</span>
                    <span className="rounded bg-slate-100 px-1.5 py-0.5 text-[10px] font-medium text-slate-600">
                      {s.learningMode}
                    </span>
                  </div>
                  <div className="mt-1 text-xs font-medium text-slate-900 line-clamp-1">
                    {s.topic || s.lectureTitle || s.subjectName}
                  </div>
                  <div className="mt-1 flex items-center justify-between text-[11px] text-slate-400">
                    <span>{s.messageCount} msgs</span>
                    {s.status === 'COMPLETED' && (
                      <span className="text-emerald-600 font-medium">Completed</span>
                    )}
                  </div>
                </button>
              );
            })
          )}
        </div>
      </div>

      {/* Main Workspace */}
      <div className="flex-1 min-w-0 rounded-2xl border border-slate-200 bg-white flex flex-col overflow-hidden">
        {showNewModal || !activeDetail ? (
          <div className="flex-1 overflow-y-auto p-8 flex items-center justify-center">
            <form onSubmit={handleStartSession} className="w-full max-w-xl space-y-5">
              <div className="text-center">
                <div className="h-12 w-12 rounded-2xl bg-indigo-100 text-indigo-600 flex items-center justify-center mx-auto mb-3">
                  <Brain className="h-6 w-6" />
                </div>
                <h2 className="text-xl font-bold text-slate-900">Start an AI Teaching Session</h2>
                <p className="text-sm text-slate-500 mt-1">
                  Pick your subject, lecture, and learning mode. Your AI professor will teach using official university notes.
                </p>
              </div>

              {error && (
                <div className="rounded-lg bg-red-50 border border-red-200 p-3 text-sm text-red-700">{error}</div>
              )}

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Subject</label>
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
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Lecture (Optional)</label>
                  <select
                    value={lectureId}
                    onChange={(e) => setLectureId(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
                  >
                    <option value="">All Subject Materials</option>
                    {lectures.map((l) => (
                      <option key={l.id} value={l.id}>
                        Lecture {l.lectureNumber}: {l.title}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-2">Learning Mode</label>
                <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
                  {MODES.map((m) => (
                    <button
                      key={m.value}
                      type="button"
                      onClick={() => setLearningMode(m.value)}
                      className={`rounded-xl border p-3 text-left transition-all cursor-pointer ${
                        learningMode === m.value
                          ? 'border-indigo-600 bg-indigo-50 ring-1 ring-indigo-600'
                          : 'border-slate-200 hover:border-indigo-300'
                      }`}
                    >
                      <div className="text-xs font-semibold text-slate-900">{m.label}</div>
                      <div className="text-[11px] text-slate-500 mt-0.5">{m.desc}</div>
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">
                  Specific Topic or Concept (Optional)
                </label>
                <input
                  type="text"
                  value={topic}
                  onChange={(e) => setTopic(e.target.value)}
                  placeholder="e.g., Dijkstra's shortest path algorithm or Banker's deadlock avoidance"
                  className="w-full rounded-lg border border-slate-300 px-3.5 py-2 text-sm"
                />
              </div>

              <button
                type="submit"
                disabled={starting || !subjectId}
                className="w-full flex items-center justify-center gap-2 rounded-xl bg-indigo-600 px-5 py-3 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60 cursor-pointer"
              >
                <Sparkles className="h-4 w-4" />
                {starting ? 'Preparing Lesson from Course Materials...' : 'Begin Interactive Session'}
              </button>
            </form>
          </div>
        ) : (
          <>
            {/* Active Session Header */}
            <div className="px-5 py-3.5 border-b border-slate-200 flex flex-wrap items-center justify-between gap-3 bg-slate-50/70">
              <div>
                <div className="flex items-center gap-2">
                  <span className="rounded bg-indigo-100 px-2 py-0.5 text-xs font-semibold text-indigo-700">
                    {activeDetail.session.subjectCode}
                  </span>
                  <span className="text-sm font-semibold text-slate-900">
                    {activeDetail.session.topic || activeDetail.session.subjectName}
                  </span>
                </div>
                {activeDetail.session.lectureTitle && (
                  <div className="text-xs text-slate-500 mt-0.5 flex items-center gap-1">
                    <BookOpen className="h-3 w-3" />
                    Lecture {activeDetail.session.lectureNumber}: {activeDetail.session.lectureTitle}
                  </div>
                )}
              </div>

              <div className="flex flex-wrap items-center gap-1.5">
                {MODES.map((m) => (
                  <button
                    key={m.value}
                    onClick={() => handleModeSwitch(m.value)}
                    className={`rounded-lg px-2.5 py-1 text-xs font-medium transition-colors cursor-pointer ${
                      activeDetail.session.learningMode === m.value
                        ? 'bg-indigo-600 text-white'
                        : 'bg-white border border-slate-200 text-slate-600 hover:bg-slate-100'
                    }`}
                  >
                    {m.label}
                  </button>
                ))}
                {activeDetail.session.status === 'ACTIVE' && (
                  <button
                    onClick={handleComplete}
                    className="ml-2 inline-flex items-center gap-1 rounded-lg bg-emerald-50 border border-emerald-200 px-2.5 py-1 text-xs font-medium text-emerald-700 hover:bg-emerald-100 cursor-pointer"
                  >
                    <CheckCircle2 className="h-3.5 w-3.5" /> Complete
                  </button>
                )}
              </div>
            </div>

            {/* Messages Feed */}
            <div className="flex-1 overflow-y-auto p-5 space-y-5">
              {error && (
                <div className="rounded-lg bg-red-50 border border-red-200 p-3 text-sm text-red-700">{error}</div>
              )}

              {activeDetail.messages.map((msg) => {
                const isAi = msg.sender === 'AI_TEACHER';
                return (
                  <div key={msg.id} className={`flex gap-3 ${isAi ? 'justify-start' : 'justify-end'}`}>
                    {isAi && (
                      <div className="h-8 w-8 rounded-lg bg-indigo-600 text-white flex items-center justify-center shrink-0 mt-0.5">
                        <Brain className="h-4 w-4" />
                      </div>
                    )}
                    <div
                      className={`max-w-3xl rounded-2xl px-4 py-3.5 text-sm shadow-xs ${
                        isAi
                          ? 'bg-white border border-slate-200 text-slate-800'
                          : 'bg-indigo-600 text-white'
                      }`}
                    >
                      {isAi ? (
                        <div className="prose-academic">
                          <ReactMarkdown remarkPlugins={[remarkGfm]}>{msg.content}</ReactMarkdown>
                        </div>
                      ) : (
                        <p className="whitespace-pre-wrap leading-relaxed">{msg.content}</p>
                      )}

                      {isAi && (
                        <CitationPanel
                          citations={msg.citations || []}
                          groundedInMaterials={msg.groundedInMaterials}
                        />
                      )}
                    </div>
                    {!isAi && (
                      <div className="h-8 w-8 rounded-lg bg-slate-200 text-slate-700 flex items-center justify-center shrink-0 mt-0.5">
                        <User className="h-4 w-4" />
                      </div>
                    )}
                  </div>
                );
              })}

              {sending && (
                <div className="flex items-center gap-3 text-sm text-slate-500">
                  <div className="h-8 w-8 rounded-lg bg-indigo-100 text-indigo-600 flex items-center justify-center animate-pulse">
                    <Brain className="h-4 w-4" />
                  </div>
                  <span>Searching course notes &amp; crafting explanation...</span>
                </div>
              )}
              <div ref={bottomRef} />
            </div>

            {/* Quick Follow-ups + Composer */}
            <div className="p-4 border-t border-slate-200 bg-slate-50/50 space-y-2.5">
              <div className="flex flex-wrap gap-1.5">
                {QUICK_PROMPTS.map((qp) => (
                  <button
                    key={qp}
                    type="button"
                    disabled={sending}
                    onClick={() => handleSend(qp)}
                    className="rounded-full bg-white border border-slate-200 px-3 py-1 text-xs text-slate-600 hover:border-indigo-300 hover:text-indigo-700 cursor-pointer"
                  >
                    {qp}
                  </button>
                ))}
              </div>
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  handleSend();
                }}
                className="flex gap-2"
              >
                <input
                  type="text"
                  value={input}
                  onChange={(e) => setInput(e.target.value)}
                  disabled={sending}
                  placeholder="Ask a question, answer your AI professor's prompt, or request an example..."
                  className="flex-1 rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-100"
                />
                <button
                  type="submit"
                  disabled={sending || !input.trim()}
                  className="inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-50 cursor-pointer"
                >
                  <Send className="h-4 w-4" />
                  Send
                </button>
              </form>
            </div>
          </>
        )}
      </div>
    </div>
  );
};
