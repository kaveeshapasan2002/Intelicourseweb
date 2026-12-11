import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { BookOpen, Brain, CheckCircle2, ClipboardCheck, FileText, Plus, X } from 'lucide-react';
import { academicsApi, materialsApi } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import type { LearningMaterial, Lecture, Subject } from '../../types';

export const SubjectsPage: React.FC = () => {
  const { user } = useAuth();
  const isStudent = user?.role === 'STUDENT';

  const [subjects, setSubjects] = useState<Subject[]>([]);
  const [selectedSubject, setSelectedSubject] = useState<Subject | null>(null);
  const [lectures, setLectures] = useState<Lecture[]>([]);
  const [materials, setMaterials] = useState<LearningMaterial[]>([]);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<string | null>(null);

  const loadSubjects = async () => {
    try {
      const list = await academicsApi.listSubjects();
      setSubjects(list);
      if (selectedSubject) {
        const refreshed = list.find((s) => s.id === selectedSubject.id) || null;
        setSelectedSubject(refreshed);
      }
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadSubjects();
  }, []);

  const openSubject = async (sub: Subject) => {
    setSelectedSubject(sub);
    const lecs = await academicsApi.listLectures(sub.id).catch(() => []);
    setLectures(lecs);
    if (!isStudent || sub.enrolled) {
      const mats = await materialsApi.list({ subjectId: sub.id }).catch(() => []);
      setMaterials(mats);
    } else {
      setMaterials([]);
    }
  };

  const toggleEnroll = async (sub: Subject) => {
    setBusyId(sub.id);
    try {
      if (sub.enrolled) {
        await academicsApi.unenroll(sub.id);
      } else {
        await academicsApi.enroll(sub.id);
      }
      await loadSubjects();
      if (selectedSubject?.id === sub.id) {
        const updated = { ...sub, enrolled: !sub.enrolled };
        setSelectedSubject(updated);
        if (updated.enrolled) {
          const mats = await materialsApi.list({ subjectId: sub.id }).catch(() => []);
          setMaterials(mats);
        } else {
          setMaterials([]);
        }
      }
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">University Subjects &amp; Lectures</h1>
        <p className="text-sm text-slate-500 mt-1">
          Enroll in your subjects to unlock official university learning materials, RAG tutoring, and quizzes.
        </p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Subject List */}
        <div className="lg:col-span-5 space-y-3">
          {loading ? (
            <div className="rounded-xl bg-white p-6 text-sm text-slate-500 border border-slate-200">Loading subjects...</div>
          ) : (
            subjects.map((sub) => {
              const active = selectedSubject?.id === sub.id;
              return (
                <div
                  key={sub.id}
                  onClick={() => openSubject(sub)}
                  className={`rounded-xl border p-4 cursor-pointer transition-all ${
                    active
                      ? 'border-indigo-500 bg-indigo-50/40 ring-1 ring-indigo-500'
                      : 'border-slate-200 bg-white hover:border-indigo-300'
                  }`}
                >
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="rounded bg-indigo-100 px-2 py-0.5 text-xs font-semibold text-indigo-700">
                          {sub.code}
                        </span>
                        <span className="text-xs text-slate-500">Sem {sub.semester} • {sub.academicYear}</span>
                      </div>
                      <h3 className="mt-2 font-semibold text-slate-900 text-sm">{sub.name}</h3>
                      <p className="text-xs text-slate-500 mt-0.5">{sub.degreeProgrammeName}</p>
                    </div>
                    {isStudent && (
                      <button
                        type="button"
                        disabled={busyId === sub.id}
                        onClick={(e) => {
                          e.stopPropagation();
                          toggleEnroll(sub);
                        }}
                        className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1.5 text-xs font-medium shrink-0 cursor-pointer ${
                          sub.enrolled
                            ? 'bg-emerald-50 text-emerald-700 border border-emerald-200 hover:bg-red-50 hover:text-red-700 hover:border-red-200'
                            : 'bg-indigo-600 text-white hover:bg-indigo-700'
                        }`}
                      >
                        {sub.enrolled ? (
                          <>
                            <CheckCircle2 className="h-3.5 w-3.5" /> Enrolled
                          </>
                        ) : (
                          <>
                            <Plus className="h-3.5 w-3.5" /> Enroll
                          </>
                        )}
                      </button>
                    )}
                  </div>
                </div>
              );
            })
          )}
        </div>

        {/* Selected Subject Details */}
        <div className="lg:col-span-7">
          {!selectedSubject ? (
            <div className="rounded-xl border border-dashed border-slate-300 bg-white p-12 text-center">
              <BookOpen className="h-10 w-10 text-slate-300 mx-auto mb-3" />
              <p className="text-sm font-medium text-slate-700">Select a subject to explore lectures and course materials</p>
            </div>
          ) : (
            <div className="rounded-xl border border-slate-200 bg-white p-6 space-y-6">
              <div className="flex items-start justify-between gap-4 border-b border-slate-100 pb-4">
                <div>
                  <span className="text-xs font-semibold text-indigo-600">
                    {selectedSubject.code} • {selectedSubject.facultyName}
                  </span>
                  <h2 className="text-xl font-bold text-slate-900 mt-0.5">{selectedSubject.name}</h2>
                  {selectedSubject.description && (
                    <p className="text-sm text-slate-600 mt-1">{selectedSubject.description}</p>
                  )}
                </div>
                <button
                  onClick={() => setSelectedSubject(null)}
                  className="text-slate-400 hover:text-slate-600 cursor-pointer"
                >
                  <X className="h-5 w-5" />
                </button>
              </div>

              {/* Lectures */}
              <div>
                <h3 className="text-sm font-semibold text-slate-900 mb-3">Lectures ({lectures.length})</h3>
                {lectures.length === 0 ? (
                  <p className="text-xs text-slate-500">No lectures added yet.</p>
                ) : (
                  <div className="space-y-2.5">
                    {lectures.map((lec) => (
                      <div
                        key={lec.id}
                        className="rounded-lg border border-slate-200 p-3.5 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
                      >
                        <div>
                          <div className="text-sm font-medium text-slate-900">
                            Lecture {lec.lectureNumber}: {lec.title}
                          </div>
                          {lec.description && <p className="text-xs text-slate-500 mt-0.5">{lec.description}</p>}
                        </div>
                        {(!isStudent || selectedSubject.enrolled) && (
                          <div className="flex items-center gap-2 shrink-0">
                            <Link
                              to={`/quizzes?subjectId=${selectedSubject.id}&lectureId=${lec.id}`}
                              className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
                            >
                              <ClipboardCheck className="h-3.5 w-3.5" /> Quiz
                            </Link>
                            <Link
                              to={`/teach?subjectId=${selectedSubject.id}&lectureId=${lec.id}`}
                              className="inline-flex items-center gap-1 rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-indigo-700"
                            >
                              <Brain className="h-3.5 w-3.5" /> Teach Me
                            </Link>
                          </div>
                        )}
                      </div>
                    ))}
                  </div>
                )}
              </div>

              {/* Materials */}
              <div>
                <h3 className="text-sm font-semibold text-slate-900 mb-3">
                  Uploaded University Materials ({materials.length})
                </h3>
                {isStudent && !selectedSubject.enrolled ? (
                  <p className="text-xs text-amber-700 bg-amber-50 border border-amber-200 rounded-lg p-3">
                    Enroll in {selectedSubject.code} to access its lecture slides, notes, and RAG knowledge base.
                  </p>
                ) : materials.length === 0 ? (
                  <p className="text-xs text-slate-500">No PDF materials uploaded for this subject yet.</p>
                ) : (
                  <div className="space-y-2">
                    {materials.map((m) => (
                      <div key={m.id} className="flex items-center justify-between rounded-lg bg-slate-50 border border-slate-200 px-3.5 py-2.5 text-xs">
                        <div className="flex items-center gap-2.5 min-w-0">
                          <FileText className="h-4 w-4 text-indigo-600 shrink-0" />
                          <div className="truncate">
                            <div className="font-medium text-slate-800 truncate">{m.title}</div>
                            <div className="text-slate-500">
                              {m.materialType.replace('_', ' ')} • {m.pageCount} pages • {m.chunkCount} indexed chunks
                            </div>
                          </div>
                        </div>
                        <span
                          className={`rounded-full px-2 py-0.5 font-medium shrink-0 ${
                            m.processingStatus === 'COMPLETED'
                              ? 'bg-emerald-100 text-emerald-700'
                              : m.processingStatus === 'FAILED'
                              ? 'bg-red-100 text-red-700'
                              : 'bg-amber-100 text-amber-700'
                          }`}
                        >
                          {m.processingStatus}
                        </span>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
