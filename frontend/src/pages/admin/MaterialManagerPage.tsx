import React, { useEffect, useRef, useState } from 'react';
import {
  CheckCircle2,
  Clock,
  Eye,
  EyeOff,
  FileText,
  FileUp,
  RefreshCw,
  Trash2,
  XCircle,
} from 'lucide-react';
import { academicsApi, materialsApi } from '../../api/client';
import type { LearningMaterial, Lecture, MaterialType, Subject } from '../../types';

export const MaterialManagerPage: React.FC = () => {
  const [subjects, setSubjects] = useState<Subject[]>([]);
  const [lectures, setLectures] = useState<Lecture[]>([]);
  const [materials, setMaterials] = useState<LearningMaterial[]>([]);

  const [subjectId, setSubjectId] = useState('');
  const [lectureId, setLectureId] = useState('');
  const [title, setTitle] = useState('');
  const [materialType, setMaterialType] = useState<MaterialType>('LECTURE_NOTES');
  const [file, setFile] = useState<File | null>(null);

  const [uploading, setUploading] = useState(false);
  const [loadingSubjects, setLoadingSubjects] = useState(true);
  const [notice, setNotice] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  const loadSubjects = async () => {
    setLoadingSubjects(true);
    try {
      const subs = await academicsApi.listSubjects();
      setSubjects(subs);
      setSubjectId((prev) => (prev && subs.some((s) => s.id === prev) ? prev : subs[0]?.id || ''));
    } catch (err: any) {
      setError(err.response?.data?.message || 'Could not load subjects. Check backend connection and retry.');
    } finally {
      setLoadingSubjects(false);
    }
  };

  const loadMaterials = async () => {
    const list = await materialsApi.list();
    setMaterials(list);
  };

  useEffect(() => {
    loadSubjects();
    loadMaterials().catch(() => {});
  }, []);

  useEffect(() => {
    if (!subjectId) {
      setLectures([]);
      return;
    }
    academicsApi.listLectures(subjectId).then(setLectures).catch(() => setLectures([]));
  }, [subjectId]);

  // Auto-poll while any material is PENDING or PROCESSING
  useEffect(() => {
    const hasPending = materials.some(
      (m) => m.processingStatus === 'PENDING' || m.processingStatus === 'PROCESSING'
    );
    if (!hasPending) return;
    const timer = setInterval(() => {
      loadMaterials().catch(() => {});
    }, 3000);
    return () => clearInterval(timer);
  }, [materials]);

  const handleUpload = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!subjectId || !file) return;
    setError(null);
    setNotice(null);
    setUploading(true);
    try {
      const res = await materialsApi.upload({
        subjectId,
        lectureId: lectureId || undefined,
        title: title.trim() || undefined,
        materialType,
        file,
      });
      setTitle('');
      setFile(null);
      if (fileInputRef.current) fileInputRef.current.value = '';
      setNotice(
        res.deduplicated
          ? `"${res.title}" is identical to an already indexed document — skipped redundant embedding.`
          : `Uploaded "${res.title}". Background text extraction, chunking, and pgvector embedding started.`
      );
      await loadMaterials();
    } catch (err: any) {
      setError(err.response?.data?.message || 'Upload failed');
    } finally {
      setUploading(false);
    }
  };

  const toggleActive = async (m: LearningMaterial) => {
    await materialsApi.update(m.id, { active: !m.active });
    await loadMaterials();
  };

  const handleReprocess = async (id: string) => {
    await materialsApi.reprocess(id);
    await loadMaterials();
  };

  const handleDelete = async (id: string) => {
    await materialsApi.delete(id);
    setMaterials((prev) => prev.filter((m) => m.id !== id));
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">University Learning Material Manager (RAG)</h1>
        <p className="text-sm text-slate-500 mt-1">
          Upload official lecture PDFs, PowerPoint slides (.pptx), tutorials, and lab sheets. Documents are extracted,
          chunked, embedded, and indexed in PostgreSQL pgvector asynchronously.
        </p>
      </div>

      {notice && (
        <div className="rounded-xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800">
          {notice}
        </div>
      )}
      {error && (
        <div className="rounded-xl bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700">{error}</div>
      )}

      {/* Upload Form */}
      <form onSubmit={handleUpload} className="rounded-xl border border-slate-200 bg-white p-6 space-y-4">
        <h2 className="text-base font-semibold text-slate-900 flex items-center gap-2">
          <FileUp className="h-4 w-4 text-indigo-600" />
          Upload Academic Document (PDF / PPTX)
        </h2>

        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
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
              {subjects.length === 0 ? (
                <option value="">{loadingSubjects ? 'Loading subjects...' : 'No subjects available'}</option>
              ) : (
                subjects.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.code} — {s.name}
                  </option>
                ))
              )}
            </select>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-700 mb-1">Lecture (Optional)</label>
            <select
              value={lectureId}
              onChange={(e) => setLectureId(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
            >
              <option value="">General Subject Reference</option>
              {lectures.map((l) => (
                <option key={l.id} value={l.id}>
                  Lecture {l.lectureNumber}: {l.title}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-700 mb-1">Material Type</label>
            <select
              value={materialType}
              onChange={(e) => setMaterialType(e.target.value as MaterialType)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm bg-white"
            >
              <option value="LECTURE_SLIDES">Lecture Slides</option>
              <option value="LECTURE_NOTES">Lecture Notes</option>
              <option value="TUTORIAL">Tutorial Sheet</option>
              <option value="LAB_SHEET">Laboratory Sheet</option>
              <option value="REFERENCE">Reference Material</option>
            </select>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label className="block text-xs font-medium text-slate-700 mb-1">Document Title (Optional)</label>
            <input
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Defaults to filename if left blank"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-700 mb-1">PDF or PowerPoint (.pdf, .pptx, max 50MB)</label>
            <input
              ref={fileInputRef}
              type="file"
              accept=".pdf,.pptx,application/pdf,application/vnd.openxmlformats-officedocument.presentationml.presentation"
              required
              onChange={(e) => setFile(e.target.files?.[0] || null)}
              className="w-full rounded-lg border border-slate-300 px-3 py-1.5 text-sm file:mr-3 file:rounded-md file:border-0 file:bg-indigo-50 file:px-3 file:py-1 file:text-xs file:font-semibold file:text-indigo-700"
            />
          </div>
        </div>

        <button
          type="submit"
          disabled={uploading || !file || !subjectId}
          className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60 cursor-pointer"
        >
          <FileUp className="h-4 w-4" />
          {uploading ? 'Uploading & Queueing Ingestion...' : 'Upload & Index for RAG'}
        </button>
      </form>

      {/* Materials Table */}
      <div className="rounded-xl border border-slate-200 bg-white overflow-hidden">
        <div className="px-5 py-4 border-b border-slate-100 flex items-center justify-between">
          <h2 className="text-sm font-semibold text-slate-900">Knowledge Base Documents ({materials.length})</h2>
          <button
            onClick={() => {
              if (subjects.length === 0) loadSubjects();
              loadMaterials().catch(() => {});
            }}
            className="inline-flex items-center gap-1 text-xs font-medium text-indigo-600 hover:text-indigo-800 cursor-pointer"
          >
            <RefreshCw className="h-3.5 w-3.5" /> Refresh Status
          </button>
        </div>

        {materials.length === 0 ? (
          <div className="p-10 text-center text-sm text-slate-500">
            No academic PDFs uploaded yet. Upload your first lecture notes above to power RAG teaching.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-slate-50 text-slate-500 uppercase tracking-wider text-[11px]">
                <tr>
                  <th className="px-4 py-3">Document</th>
                  <th className="px-4 py-3">Subject / Lecture</th>
                  <th className="px-4 py-3">RAG Status</th>
                  <th className="px-4 py-3">Pages / Chunks</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {materials.map((m) => (
                  <tr key={m.id} className={!m.active ? 'opacity-60 bg-slate-50/60' : ''}>
                    <td className="px-4 py-3">
                      <div className="flex items-center gap-2">
                        <FileText className="h-4 w-4 text-indigo-600 shrink-0" />
                        <div>
                          <div className="font-semibold text-slate-900">{m.title}</div>
                          <div className="text-slate-500">
                            {m.fileName} • {m.materialType.replace('_', ' ')}
                          </div>
                        </div>
                      </div>
                    </td>
                    <td className="px-4 py-3">
                      <div className="font-medium text-slate-800">{m.subjectCode}</div>
                      <div className="text-slate-500">
                        {m.lectureNumber ? `Lecture ${m.lectureNumber}: ${m.lectureTitle}` : 'General Subject'}
                      </div>
                    </td>
                    <td className="px-4 py-3">
                      <StatusBadge status={m.processingStatus} />
                      {m.errorMessage && (
                        <div className="text-[11px] text-red-600 mt-1 max-w-xs truncate" title={m.errorMessage}>
                          {m.errorMessage}
                        </div>
                      )}
                    </td>
                    <td className="px-4 py-3 text-slate-700">
                      {m.pageCount} pages / {m.chunkCount} chunks
                    </td>
                    <td className="px-4 py-3 text-right">
                      <div className="inline-flex items-center gap-1.5">
                        <button
                          onClick={() => toggleActive(m)}
                          title={m.active ? 'Hide from RAG retrieval' : 'Enable for RAG retrieval'}
                          className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-100 cursor-pointer"
                        >
                          {m.active ? <Eye className="h-3.5 w-3.5" /> : <EyeOff className="h-3.5 w-3.5" />}
                        </button>
                        <button
                          onClick={() => handleReprocess(m.id)}
                          title="Re-run RAG ingestion"
                          className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-100 cursor-pointer"
                        >
                          <RefreshCw className="h-3.5 w-3.5" />
                        </button>
                        <button
                          onClick={() => handleDelete(m.id)}
                          title="Delete document and vectors"
                          className="rounded-lg border border-red-200 p-1.5 text-red-600 hover:bg-red-50 cursor-pointer"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};

const StatusBadge: React.FC<{ status: LearningMaterial['processingStatus'] }> = ({ status }) => {
  if (status === 'COMPLETED') {
    return (
      <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 border border-emerald-200 px-2.5 py-0.5 text-[11px] font-medium text-emerald-700">
        <CheckCircle2 className="h-3 w-3" /> Indexed
      </span>
    );
  }
  if (status === 'FAILED') {
    return (
      <span className="inline-flex items-center gap-1 rounded-full bg-red-50 border border-red-200 px-2.5 py-0.5 text-[11px] font-medium text-red-700">
        <XCircle className="h-3 w-3" /> Failed
      </span>
    );
  }
  return (
    <span className="inline-flex items-center gap-1 rounded-full bg-amber-50 border border-amber-200 px-2.5 py-0.5 text-[11px] font-medium text-amber-700 animate-pulse">
      <Clock className="h-3 w-3" /> {status}
    </span>
  );
};
