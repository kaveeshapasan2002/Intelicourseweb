import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertTriangle, Award, Brain, CheckCircle2, Sparkles, TrendingUp } from 'lucide-react';
import { analyticsApi } from '../../api/client';
import type { StudentProgressDashboard } from '../../types';

export const ProgressDashboardPage: React.FC = () => {
  const [data, setData] = useState<StudentProgressDashboard | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    analyticsApi
      .getMyProgress()
      .then(setData)
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return <div className="text-sm text-slate-500">Loading your learning analytics...</div>;
  }

  if (!data) {
    return <div className="text-sm text-slate-500">Could not load progress data.</div>;
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Learning Progress &amp; Analytics</h1>
        <p className="text-sm text-slate-500 mt-1">
          Track topic mastery, identify weak areas early, and follow personalized study recommendations.
        </p>
      </div>

      {/* Summary Stats */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatBox label="Enrolled Subjects" value={data.enrolledSubjectsCount} />
        <StatBox label="Teaching Sessions" value={`${data.completedSessionsCount} / ${data.totalSessionsCount} completed`} />
        <StatBox label="Quizzes Submitted" value={data.quizzesCompletedCount} />
        <StatBox label="Average Quiz Score" value={`${Math.round(data.averageQuizPercentage)}%`} highlight />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Weak Areas */}
        <div className="rounded-xl border border-amber-200 bg-white p-5">
          <h2 className="text-sm font-semibold text-slate-900 flex items-center gap-2 mb-3">
            <AlertTriangle className="h-4 w-4 text-amber-500" />
            Areas Needing Attention ({data.weakTopics.length})
          </h2>
          {data.weakTopics.length === 0 ? (
            <p className="text-xs text-slate-500">
              No weak areas detected yet. Complete quizzes to surface topic gaps automatically.
            </p>
          ) : (
            <div className="space-y-2.5">
              {data.weakTopics.map((t) => (
                <div key={t.id} className="rounded-lg bg-amber-50/70 border border-amber-200 p-3 flex items-center justify-between gap-3">
                  <div>
                    <div className="text-xs font-semibold text-amber-800">{t.subjectCode} • {t.topicName}</div>
                    <div className="text-[11px] text-amber-700 mt-0.5">
                      Mastery: {Math.round(t.masteryScore)}% • {t.correctCount}/{t.quizAttempts} quiz questions mastered
                    </div>
                  </div>
                  <Link
                    to={`/teach?subjectId=${t.subjectId}${t.lectureId ? `&lectureId=${t.lectureId}` : ''}&mode=REVISION&topic=${encodeURIComponent(t.topicName)}`}
                    className="rounded-lg bg-amber-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-amber-700 shrink-0"
                  >
                    Revise Now
                  </Link>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Strong Areas */}
        <div className="rounded-xl border border-emerald-200 bg-white p-5">
          <h2 className="text-sm font-semibold text-slate-900 flex items-center gap-2 mb-3">
            <Award className="h-4 w-4 text-emerald-600" />
            Strong Knowledge Areas ({data.strongTopics.length})
          </h2>
          {data.strongTopics.length === 0 ? (
            <p className="text-xs text-slate-500">
              Score 75%+ on topic quizzes to build your strong areas list.
            </p>
          ) : (
            <div className="space-y-2.5">
              {data.strongTopics.map((t) => (
                <div key={t.id} className="rounded-lg bg-emerald-50/70 border border-emerald-200 p-3 flex items-center justify-between">
                  <div>
                    <div className="text-xs font-semibold text-emerald-900">{t.subjectCode} • {t.topicName}</div>
                    <div className="text-[11px] text-emerald-700 mt-0.5">
                      Mastery: {Math.round(t.masteryScore)}% • {t.sessionsCount} sessions
                    </div>
                  </div>
                  <CheckCircle2 className="h-5 w-5 text-emerald-600 shrink-0" />
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* All Topic Mastery Table */}
      <div className="rounded-xl border border-slate-200 bg-white p-5">
        <h2 className="text-sm font-semibold text-slate-900 flex items-center gap-2 mb-4">
          <TrendingUp className="h-4 w-4 text-indigo-600" />
          Topic Mastery Breakdown
        </h2>
        {data.topicMasteries.length === 0 ? (
          <p className="text-xs text-slate-500">
            Start a teaching session or take a quiz to populate your topic mastery profile.
          </p>
        ) : (
          <div className="space-y-3">
            {data.topicMasteries.map((m) => (
              <div key={m.id} className="space-y-1">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-medium text-slate-800">
                    <span className="text-indigo-600 font-semibold">{m.subjectCode}</span> — {m.topicName}
                  </span>
                  <span className="font-semibold text-slate-700">{Math.round(m.masteryScore)}%</span>
                </div>
                <div className="h-2 w-full rounded-full bg-slate-100 overflow-hidden">
                  <div
                    className={`h-full rounded-full ${
                      m.masteryScore >= 75
                        ? 'bg-emerald-500'
                        : m.masteryScore >= 50
                        ? 'bg-indigo-500'
                        : 'bg-amber-500'
                    }`}
                    style={{ width: `${Math.min(100, Math.max(4, Math.round(m.masteryScore)))}%` }}
                  />
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Personalized Recommendations */}
      {data.recommendations.length > 0 && (
        <div className="rounded-xl border border-indigo-200 bg-indigo-50/50 p-5">
          <h2 className="text-sm font-semibold text-slate-900 flex items-center gap-2 mb-3">
            <Sparkles className="h-4 w-4 text-indigo-600" />
            Personalized Study Recommendations
          </h2>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {data.recommendations.map((rec, i) => (
              <div key={i} className="rounded-lg bg-white border border-slate-200 p-4 flex items-center justify-between gap-3">
                <div>
                  <div className="text-xs font-semibold text-indigo-600">
                    {rec.subjectCode} • {rec.recommendedMode}
                  </div>
                  <div className="text-sm font-medium text-slate-900 mt-0.5">{rec.topic}</div>
                  <div className="text-xs text-slate-500 mt-0.5">{rec.reason}</div>
                </div>
                <Link
                  to={`/teach?subjectId=${rec.subjectId}${rec.lectureId ? `&lectureId=${rec.lectureId}` : ''}&mode=${rec.recommendedMode}&topic=${encodeURIComponent(rec.topic)}`}
                  className="inline-flex items-center gap-1 rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-indigo-700 shrink-0"
                >
                  <Brain className="h-3.5 w-3.5" /> Study
                </Link>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};

const StatBox: React.FC<{ label: string; value: string | number; highlight?: boolean }> = ({
  label,
  value,
  highlight,
}) => (
  <div className="rounded-xl border border-slate-200 bg-white p-5">
    <div className="text-xs font-medium text-slate-500">{label}</div>
    <div className={`text-2xl font-bold mt-1 ${highlight ? 'text-indigo-600' : 'text-slate-900'}`}>
      {value}
    </div>
  </div>
);
