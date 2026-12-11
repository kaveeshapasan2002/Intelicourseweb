import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, BookOpen, Brain, ClipboardCheck, Sparkles, TrendingUp } from 'lucide-react';
import { academicsApi, analyticsApi } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import type { StudentProgressDashboard, Subject } from '../../types';

export const StudentDashboard: React.FC = () => {
  const { user } = useAuth();
  const [subjects, setSubjects] = useState<Subject[]>([]);
  const [progress, setProgress] = useState<StudentProgressDashboard | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      academicsApi.listMySubjects().catch(() => []),
      analyticsApi.getMyProgress().catch(() => null),
    ])
      .then(([subs, prog]) => {
        setSubjects(subs);
        setProgress(prog);
      })
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="space-y-8">
      <div className="rounded-2xl bg-gradient-to-r from-indigo-600 via-indigo-700 to-violet-700 p-6 lg:p-8 text-white shadow-lg">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div>
            <div className="inline-flex items-center gap-1.5 rounded-full bg-white/15 px-3 py-1 text-xs font-medium mb-3">
              <Sparkles className="h-3.5 w-3.5" />
              {user?.degreeProgrammeName || 'University Learning Portal'}
            </div>
            <h1 className="text-2xl lg:text-3xl font-bold">Welcome back, {user?.fullName}</h1>
            <p className="mt-1.5 text-indigo-100 text-sm max-w-2xl">
              Learn concepts deeply with step-by-step explanations grounded directly in your university lecture notes,
              practice actively, and track your exam readiness.
            </p>
          </div>
          <Link
            to="/teach"
            className="inline-flex items-center gap-2 rounded-xl bg-white px-5 py-3 text-sm font-semibold text-indigo-700 shadow hover:bg-indigo-50 shrink-0"
          >
            <Brain className="h-4 w-4" />
            Start AI Teaching Session
            <ArrowRight className="h-4 w-4" />
          </Link>
        </div>
      </div>

      {/* Metrics Row */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <MetricCard
          label="Enrolled Subjects"
          value={loading ? '—' : String(subjects.length)}
          icon={<BookOpen className="h-5 w-5 text-indigo-600" />}
          accent="bg-indigo-50"
        />
        <MetricCard
          label="Teaching Sessions"
          value={loading ? '—' : String(progress?.totalSessionsCount ?? 0)}
          icon={<Brain className="h-5 w-5 text-violet-600" />}
          accent="bg-violet-50"
        />
        <MetricCard
          label="Quizzes Completed"
          value={loading ? '—' : String(progress?.quizzesCompletedCount ?? 0)}
          icon={<ClipboardCheck className="h-5 w-5 text-emerald-600" />}
          accent="bg-emerald-50"
        />
        <MetricCard
          label="Avg. Quiz Score"
          value={loading ? '—' : `${Math.round(progress?.averageQuizPercentage ?? 0)}%`}
          icon={<TrendingUp className="h-5 w-5 text-amber-600" />}
          accent="bg-amber-50"
        />
      </div>

      {/* Enrolled Subjects */}
      <div>
        <div className="flex items-center justify-between mb-4">
          <h2 className="text-lg font-semibold text-slate-900">Your Enrolled Subjects</h2>
          <Link to="/subjects" className="text-sm font-medium text-indigo-600 hover:text-indigo-800">
            Browse All Subjects →
          </Link>
        </div>

        {subjects.length === 0 ? (
          <div className="rounded-xl border border-dashed border-slate-300 bg-white p-8 text-center">
            <p className="text-sm text-slate-600">You haven&apos;t enrolled in any subjects yet.</p>
            <Link
              to="/subjects"
              className="mt-3 inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700"
            >
              Browse &amp; Enroll
            </Link>
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
            {subjects.map((sub) => (
              <div
                key={sub.id}
                className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm hover:shadow-md transition-shadow flex flex-col justify-between"
              >
                <div>
                  <div className="flex items-center justify-between gap-2">
                    <span className="rounded-md bg-indigo-50 px-2.5 py-1 text-xs font-semibold text-indigo-700">
                      {sub.code}
                    </span>
                    <span className="text-xs text-slate-500">
                      Sem {sub.semester} • {sub.academicYear}
                    </span>
                  </div>
                  <h3 className="mt-3 text-base font-semibold text-slate-900">{sub.name}</h3>
                  <p className="mt-1.5 text-xs text-slate-600 line-clamp-2">
                    {sub.description || 'University course materials and personalized AI tutoring.'}
                  </p>
                </div>

                <div className="mt-4 pt-3 border-t border-slate-100 flex items-center justify-between gap-2">
                  <span className="text-xs text-slate-500">{sub.lectureCount} lectures</span>
                  <div className="flex items-center gap-2">
                    <Link
                      to={`/quizzes?subjectId=${sub.id}`}
                      className="rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
                    >
                      Quiz
                    </Link>
                    <Link
                      to={`/teach?subjectId=${sub.id}`}
                      className="rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-indigo-700"
                    >
                      Learn Now
                    </Link>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Personalized Recommendations */}
      {progress && progress.recommendations.length > 0 && (
        <div className="rounded-xl border border-indigo-100 bg-indigo-50/50 p-5">
          <h2 className="text-base font-semibold text-slate-900 mb-3">Recommended Next Study Steps</h2>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {progress.recommendations.slice(0, 4).map((rec, i) => (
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
                  className="rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-indigo-700 shrink-0"
                >
                  Start
                </Link>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};

const MetricCard: React.FC<{ label: string; value: string; icon: React.ReactNode; accent: string }> = ({
  label,
  value,
  icon,
  accent,
}) => (
  <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm flex items-center gap-4">
    <div className={`h-11 w-11 rounded-xl ${accent} flex items-center justify-center shrink-0`}>{icon}</div>
    <div>
      <div className="text-xs font-medium text-slate-500">{label}</div>
      <div className="text-2xl font-bold text-slate-900">{value}</div>
    </div>
  </div>
);
