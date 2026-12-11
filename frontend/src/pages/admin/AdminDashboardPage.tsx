import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertCircle,
  BookOpen,
  Brain,
  CheckCircle2,
  ClipboardCheck,
  Clock,
  FileUp,
  Settings,
  Users,
} from 'lucide-react';
import { analyticsApi } from '../../api/client';
import type { AdminOverviewStats } from '../../types';

export const AdminDashboardPage: React.FC = () => {
  const [stats, setStats] = useState<AdminOverviewStats | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    analyticsApi
      .getAdminOverview()
      .then(setStats)
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Administrator &amp; Lecturer Overview</h1>
          <p className="text-sm text-slate-500 mt-1">
            Monitor university learning materials, RAG vector indexing health, and student learning activity.
          </p>
        </div>
        <div className="flex gap-2.5">
          <Link
            to="/admin/academics"
            className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            <Settings className="h-4 w-4" /> Manage Courses
          </Link>
          <Link
            to="/admin/materials"
            className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700"
          >
            <FileUp className="h-4 w-4" /> Upload PDF Material
          </Link>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <AdminCard
          label="Registered Students"
          value={loading ? '—' : String(stats?.totalStudents ?? 0)}
          icon={<Users className="h-5 w-5 text-indigo-600" />}
          bg="bg-indigo-50"
        />
        <AdminCard
          label="Active Subjects"
          value={loading ? '—' : String(stats?.totalSubjects ?? 0)}
          icon={<BookOpen className="h-5 w-5 text-violet-600" />}
          bg="bg-violet-50"
        />
        <AdminCard
          label="AI Teaching Sessions"
          value={loading ? '—' : String(stats?.totalTeachingSessions ?? 0)}
          icon={<Brain className="h-5 w-5 text-emerald-600" />}
          bg="bg-emerald-50"
        />
        <AdminCard
          label="Quizzes Completed"
          value={loading ? '—' : String(stats?.totalQuizzesCompleted ?? 0)}
          icon={<ClipboardCheck className="h-5 w-5 text-amber-600" />}
          bg="bg-amber-50"
        />
      </div>

      {/* RAG Pipeline Health */}
      <div className="rounded-xl border border-slate-200 bg-white p-6">
        <h2 className="text-base font-semibold text-slate-900 mb-4">RAG Knowledge Base Indexing Status</h2>
        <div className="grid grid-cols-1 sm:grid-cols-4 gap-4">
          <div className="rounded-lg bg-slate-50 border border-slate-200 p-4">
            <div className="text-xs text-slate-500">Total Uploaded PDFs</div>
            <div className="text-2xl font-bold text-slate-900 mt-1">{stats?.totalMaterials ?? 0}</div>
          </div>
          <div className="rounded-lg bg-emerald-50 border border-emerald-200 p-4">
            <div className="flex items-center gap-1.5 text-xs font-medium text-emerald-700">
              <CheckCircle2 className="h-4 w-4" /> Indexed &amp; Searchable
            </div>
            <div className="text-2xl font-bold text-emerald-900 mt-1">{stats?.indexedMaterials ?? 0}</div>
          </div>
          <div className="rounded-lg bg-amber-50 border border-amber-200 p-4">
            <div className="flex items-center gap-1.5 text-xs font-medium text-amber-700">
              <Clock className="h-4 w-4" /> Pending / Processing
            </div>
            <div className="text-2xl font-bold text-amber-900 mt-1">{stats?.processingMaterials ?? 0}</div>
          </div>
          <div className="rounded-lg bg-red-50 border border-red-200 p-4">
            <div className="flex items-center gap-1.5 text-xs font-medium text-red-700">
              <AlertCircle className="h-4 w-4" /> Failed Ingestion
            </div>
            <div className="text-2xl font-bold text-red-900 mt-1">{stats?.failedMaterials ?? 0}</div>
          </div>
        </div>
      </div>
    </div>
  );
};

const AdminCard: React.FC<{ label: string; value: string; icon: React.ReactNode; bg: string }> = ({
  label,
  value,
  icon,
  bg,
}) => (
  <div className="rounded-xl border border-slate-200 bg-white p-5 flex items-center gap-4">
    <div className={`h-11 w-11 rounded-xl ${bg} flex items-center justify-center shrink-0`}>{icon}</div>
    <div>
      <div className="text-xs font-medium text-slate-500">{label}</div>
      <div className="text-2xl font-bold text-slate-900">{value}</div>
    </div>
  </div>
);
