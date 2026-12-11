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
  X,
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
  const [files, setFiles] = useState<File[]>([]);
  const [dragActive, setDragActive] = useState(false);

  const [uploading, setUploading] = useState(false);
  const [uploadProgress, setUploadProgress] = useState<{ current: number; total: number; fileName: string } | null>(
    null
  );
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

  const addSelectedFiles = (incoming: FileList | File[]) => {
    const valid = Array.from(incoming).filter((f) => {
      const lower = f.name.toLowerCase();
      return lower.endsWith('.pdf') || lower.endsWith('.pptx') || lower.endsWith('.txt');
    });
    if (valid.length < incoming.length) {
      setError('Some files were skipped — only .pdf, .pptx, and .txt documents are supported.');
    } else {
      setError(null);
    }
    setFiles((prev) => {
      const existingKeys = new Set(prev.map((f) => `${f.name}-${f.size}`));
      const uniqueNew = valid.filter((f) => !existingKeys.has(`${f.name}-${f.size}`));
      return [...prev, ...uniqueNew];
    });
  };

  const removeFile = (index: number) => {
    setFiles((prev) => prev.filter((_, i) => i !== index));
  };

  const handleDrop = (e: React.DragEvent) => {
    e.preventDefault();
    setDragActive(false);
    if (e.dataTransfer.files && e.dataTransfer.files.length > 0) {
      addSelectedFiles(e.dataTransfer.files);
    }
  };

  const handleUpload = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!subjectId || files.length === 0) return;
    setError(null);
    setNotice(null);
    setUploading(true);

    let queuedCount = 0;
    let deduplicatedCount = 0;
    const failedFiles: string[] = [];

    try {
      for (let i = 0; i < files.length; i++) {
        const f = files[i];
        setUploadProgress({ current: i + 1, total: files.length, fileName: f.name });
        try {
          const res = await materialsApi.upload({
            subjectId,
            lectureId: lectureId || undefined,
            title: files.length === 1 && title.trim() ? title.trim() : undefined,
            materialType,
            file: f,
          });
          if (res.deduplicated) {
            deduplicatedCount++;
          } else {
            queuedCount++;
          }
        } catch (err: any) {
          const reason = err.response?.data?.message || 'Upload failed';
          failedFiles.push(`${f.name} (${reason})`);
        }
      }

      setTitle('');
      setFiles([]);
      if (fileInputRef.current) fileInputRef.current.value = '';

      const summaryParts: string[] = [];
      if (queuedCount > 0) {
        summaryParts.push(
          `${queuedCount} ${queuedCount === 1 ? 'document' : 'documents'} queued for RAG extraction & embedding`
        );
      }
      if (deduplicatedCount > 0) {
        summaryParts.push(`${deduplicatedCount} already indexed (skipped duplicate)`);
      }
      if (summaryParts.length > 0) {
        setNotice(summaryParts.join(' • ') + '.');
      }
      if (failedFiles.length > 0) {
        setError(`Failed to upload ${failedFiles.length} file(s): ${failedFiles.join('; ')}`);
      }
      await loadMaterials();
    } finally {
      setUploading(false);
      setUploadProgress(null);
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

  const formatSize = (bytes: number) => {
    if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">University Learning Material Manager (RAG)</h1>
        <p className="text-sm text-slate-500 mt-1">
          Upload one or multiple lecture PDFs, PowerPoint slides (.pptx), plain text notes (.txt), tutorials, and lab
          sheets at once. Documents are extracted, chunked, embedded, and indexed in PostgreSQL pgvector asynchronously.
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
          Upload Academic Documents (PDF / PPTX / TXT)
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

        <div>
          <label className="block text-xs font-medium text-slate-700 mb-1">
            Document Title (Optional — single file only)
          </label>
          <input
            type="text"
            disabled={files.length > 1}
            value={files.length > 1 ? '' : title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder={
              files.length > 1
                ? 'Multiple files selected — each file will use its own filename as title'
                : 'Defaults to filename if left blank'
            }
            className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm disabled:bg-slate-50 disabled:text-slate-400"
          />
        </div>

        {/* Multi-file Drag & Drop Zone */}
        <div>
          <label className="block text-xs font-medium text-slate-700 mb-1">
            Select or Drag &amp; Drop Multiple Files (.pdf, .pptx, .txt — up to 50MB each)
          </label>
          <div
            onDragOver={(e) => {
              e.preventDefault();
              setDragActive(true);
            }}
            onDragLeave={() => setDragActive(false)}
            onDrop={handleDrop}
            onClick={() => fileInputRef.current?.click()}
            className={`rounded-xl border-2 border-dashed p-6 text-center transition-colors cursor-pointer ${
              dragActive
                ? 'border-indigo-500 bg-indigo-50/70'
                : 'border-slate-300 bg-slate-50/60 hover:border-indigo-400 hover:bg-indigo-50/30'
            }`}
          >
            <input
              ref={fileInputRef}
              type="file"
              multiple
              accept=".pdf,.pptx,.txt,application/pdf,application/vnd.openxmlformats-officedocument.presentationml.presentation,text/plain"
              onChange={(e) => {
                if (e.target.files && e.target.files.length > 0) {
                  addSelectedFiles(e.target.files);
                }
                e.target.value = '';
              }}
              className="hidden"
            />
            <FileUp className="h-7 w-7 text-indigo-500 mx-auto mb-2" />
            <p className="text-sm font-medium text-slate-700">
              Click to browse or drag &amp; drop multiple PDF / PPTX / TXT files here
            </p>
            <p className="text-xs text-slate-500 mt-1">
              You can select several lecture decks and notes at once — all will be indexed in parallel
            </p>
          </div>

          {files.length > 0 && (
            <div className="mt-3 space-y-2">
              <div className="flex items-center justify-between text-xs text-slate-600">
                <span className="font-semibold">
                  {files.length} {files.length === 1 ? 'file' : 'files'} ready to upload
                </span>
                <button
                  type="button"
                  onClick={() => setFiles([])}
                  className="text-red-600 hover:text-red-700 font-medium cursor-pointer"
                >
                  Clear all
                </button>
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 max-h-48 overflow-y-auto pr-1">
                {files.map((f, idx) => (
                  <div
                    key={`${f.name}-${f.size}-${idx}`}
                    className="flex items-center justify-between gap-2 rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs"
                  >
                    <div className="flex items-center gap-2 min-w-0">
                      <FileText className="h-4 w-4 text-indigo-600 shrink-0" />
                      <span className="truncate font-medium text-slate-800">{f.name}</span>
                      <span className="text-slate-400 shrink-0">({formatSize(f.size)})</span>
                    </div>
                    <button
                      type="button"
                      disabled={uploading}
                      onClick={() => removeFile(idx)}
                      className="text-slate-400 hover:text-red-600 cursor-pointer shrink-0"
                    >
                      <X className="h-3.5 w-3.5" />
                    </button>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>

        {uploadProgress && (
          <div className="space-y-1.5">
            <div className="flex items-center justify-between text-xs font-medium text-indigo-700">
              <span className="truncate">
                Uploading {uploadProgress.current} of {uploadProgress.total}: {uploadProgress.fileName}
              </span>
              <span>{Math.round((uploadProgress.current / uploadProgress.total) * 100)}%</span>
            </div>
            <div className="h-2 w-full rounded-full bg-indigo-100 overflow-hidden">
              <div
                className="h-full rounded-full bg-indigo-600 transition-all"
                style={{ width: `${Math.round((uploadProgress.current / uploadProgress.total) * 100)}%` }}
              />
            </div>
          </div>
        )}

        <button
          type="submit"
          disabled={uploading || files.length === 0 || !subjectId}
          className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60 cursor-pointer"
        >
          <FileUp className="h-4 w-4" />
          {uploading
            ? `Uploading (${uploadProgress?.current ?? 1}/${uploadProgress?.total ?? files.length})...`
            : files.length > 1
            ? `Upload & Index ${files.length} Documents for RAG`
            : 'Upload & Index for RAG'}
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
            No academic documents uploaded yet. Upload your first PDF or PPTX lecture slides above to power RAG teaching.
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
