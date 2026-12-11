import React, { useEffect, useState } from 'react';
import { Plus, Trash2 } from 'lucide-react';
import { academicsApi } from '../../api/client';
import type { DegreeProgramme, Faculty, Lecture, Subject } from '../../types';

export const AcademicManagerPage: React.FC = () => {
  const [faculties, setFaculties] = useState<Faculty[]>([]);
  const [programmes, setProgrammes] = useState<DegreeProgramme[]>([]);
  const [subjects, setSubjects] = useState<Subject[]>([]);
  const [selectedSubjectId, setSelectedSubjectId] = useState('');
  const [lectures, setLectures] = useState<Lecture[]>([]);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  // Subject form
  const [progId, setProgId] = useState('');
  const [subCode, setSubCode] = useState('');
  const [subName, setSubName] = useState('');
  const [semester, setSemester] = useState(1);
  const [academicYear, setAcademicYear] = useState('2025/2026');
  const [subDesc, setSubDesc] = useState('');

  // Lecture form
  const [lecNumber, setLecNumber] = useState(1);
  const [lecTitle, setLecTitle] = useState('');
  const [lecDesc, setLecDesc] = useState('');

  const loadAll = async () => {
    const [facs, progs, subs] = await Promise.all([
      academicsApi.listFaculties(),
      academicsApi.listProgrammes(),
      academicsApi.listSubjects(),
    ]);
    setFaculties(facs);
    setProgrammes(progs);
    setSubjects(subs);
    if (!progId && progs.length > 0) setProgId(progs[0].id);
    if (!selectedSubjectId && subs.length > 0) setSelectedSubjectId(subs[0].id);
  };

  useEffect(() => {
    loadAll().catch(() => {});
  }, []);

  useEffect(() => {
    if (!selectedSubjectId) {
      setLectures([]);
      return;
    }
    academicsApi
      .listLectures(selectedSubjectId)
      .then((list) => {
        setLectures(list);
        setLecNumber(list.length + 1);
      })
      .catch(() => {});
  }, [selectedSubjectId]);

  const handleCreateSubject = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setMessage(null);
    try {
      const created = await academicsApi.createSubject({
        degreeProgrammeId: progId,
        code: subCode,
        name: subName,
        semester,
        academicYear,
        description: subDesc,
      });
      setSubCode('');
      setSubName('');
      setSubDesc('');
      setMessage(`Created subject ${created.code} — ${created.name}`);
      await loadAll();
      setSelectedSubjectId(created.id);
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to create subject');
    }
  };

  const handleCreateLecture = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedSubjectId) return;
    setError(null);
    setMessage(null);
    try {
      const created = await academicsApi.createLecture({
        subjectId: selectedSubjectId,
        lectureNumber: lecNumber,
        title: lecTitle,
        description: lecDesc,
      });
      setLecTitle('');
      setLecDesc('');
      setMessage(`Added Lecture ${created.lectureNumber}: ${created.title}`);
      const list = await academicsApi.listLectures(selectedSubjectId);
      setLectures(list);
      setLecNumber(list.length + 1);
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to add lecture');
    }
  };

  const handleDeleteLecture = async (id: string) => {
    await academicsApi.deleteLecture(id);
    setLectures((prev) => prev.filter((l) => l.id !== id));
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Academic Catalog Management</h1>
        <p className="text-sm text-slate-500 mt-1">
          Organize subjects and lectures by faculty, degree programme, semester, and academic year ({faculties.length}{' '}
          faculties, {programmes.length} programmes).
        </p>
      </div>

      {message && (
        <div className="rounded-lg bg-emerald-50 border border-emerald-200 px-4 py-2.5 text-sm text-emerald-800">
          {message}
        </div>
      )}
      {error && (
        <div className="rounded-lg bg-red-50 border border-red-200 px-4 py-2.5 text-sm text-red-700">{error}</div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Create Subject */}
        <form onSubmit={handleCreateSubject} className="rounded-xl border border-slate-200 bg-white p-5 space-y-3.5">
          <h2 className="text-base font-semibold text-slate-900">Add New Subject</h2>

          <div>
            <label className="block text-xs font-medium text-slate-700 mb-1">Degree Programme</label>
            <select
              required
              value={progId}
              onChange={(e) => setProgId(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
            >
              {programmes.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.code} — {p.name}
                </option>
              ))}
            </select>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">Subject Code</label>
              <input
                required
                value={subCode}
                onChange={(e) => setSubCode(e.target.value)}
                placeholder="CS401"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">Academic Year</label>
              <input
                required
                value={academicYear}
                onChange={(e) => setAcademicYear(e.target.value)}
                placeholder="2025/2026"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>

          <div className="grid grid-cols-3 gap-3">
            <div className="col-span-2">
              <label className="block text-xs font-medium text-slate-700 mb-1">Subject Name</label>
              <input
                required
                value={subName}
                onChange={(e) => setSubName(e.target.value)}
                placeholder="Artificial Intelligence"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">Semester</label>
              <input
                type="number"
                min={1}
                max={8}
                required
                value={semester}
                onChange={(e) => setSemester(Number(e.target.value))}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-700 mb-1">Description</label>
            <textarea
              rows={2}
              value={subDesc}
              onChange={(e) => setSubDesc(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>

          <button
            type="submit"
            className="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 cursor-pointer"
          >
            <Plus className="h-4 w-4" /> Create Subject
          </button>
        </form>

        {/* Manage Lectures for Selected Subject */}
        <div className="rounded-xl border border-slate-200 bg-white p-5 space-y-4">
          <div className="flex items-center justify-between gap-3">
            <h2 className="text-base font-semibold text-slate-900">Manage Lectures</h2>
            <select
              value={selectedSubjectId}
              onChange={(e) => setSelectedSubjectId(e.target.value)}
              className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm bg-white"
            >
              {subjects.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.code} — {s.name}
                </option>
              ))}
            </select>
          </div>

          <form onSubmit={handleCreateLecture} className="space-y-3 border-b border-slate-100 pb-4">
            <div className="grid grid-cols-4 gap-2.5">
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">Lec #</label>
                <input
                  type="number"
                  min={1}
                  required
                  value={lecNumber}
                  onChange={(e) => setLecNumber(Number(e.target.value))}
                  className="w-full rounded-lg border border-slate-300 px-2.5 py-2 text-sm"
                />
              </div>
              <div className="col-span-3">
                <label className="block text-xs font-medium text-slate-700 mb-1">Lecture Title</label>
                <input
                  required
                  value={lecTitle}
                  onChange={(e) => setLecTitle(e.target.value)}
                  placeholder="Dynamic Programming & Memoization"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            </div>
            <input
              value={lecDesc}
              onChange={(e) => setLecDesc(e.target.value)}
              placeholder="Short lecture synopsis (optional)"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
            <button
              type="submit"
              className="inline-flex items-center gap-1.5 rounded-lg bg-slate-900 px-4 py-2 text-xs font-semibold text-white hover:bg-slate-800 cursor-pointer"
            >
              <Plus className="h-3.5 w-3.5" /> Add Lecture
            </button>
          </form>

          <div className="space-y-2 max-h-64 overflow-y-auto">
            {lectures.map((l) => (
              <div key={l.id} className="flex items-center justify-between rounded-lg bg-slate-50 border border-slate-200 px-3.5 py-2.5 text-xs">
                <div>
                  <div className="font-semibold text-slate-800">
                    Lecture {l.lectureNumber}: {l.title}
                  </div>
                  {l.description && <div className="text-slate-500 mt-0.5">{l.description}</div>}
                </div>
                <button
                  onClick={() => handleDeleteLecture(l.id)}
                  className="text-slate-400 hover:text-red-600 cursor-pointer"
                  title="Delete lecture"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
