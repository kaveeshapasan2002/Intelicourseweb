import React, { useState } from 'react';
import { BookOpen, ChevronDown, ChevronUp, FileText, ShieldCheck, Info } from 'lucide-react';
import type { Citation } from '../types';

interface Props {
  citations: Citation[];
  groundedInMaterials: boolean;
}

export const CitationPanel: React.FC<Props> = ({ citations, groundedInMaterials }) => {
  const [expanded, setExpanded] = useState(false);

  return (
    <div className="mt-3 border-t border-slate-100 pt-2.5">
      <div className="flex flex-wrap items-center justify-between gap-2">
        {groundedInMaterials ? (
          <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-50 px-2.5 py-0.5 text-xs font-medium text-emerald-700 border border-emerald-200">
            <ShieldCheck className="h-3.5 w-3.5" />
            Grounded in University Materials ({citations.length} {citations.length === 1 ? 'source' : 'sources'})
          </span>
        ) : (
          <span className="inline-flex items-center gap-1.5 rounded-full bg-amber-50 px-2.5 py-0.5 text-xs font-medium text-amber-700 border border-amber-200">
            <Info className="h-3.5 w-3.5" />
            General Academic Guidance (no matching uploaded PDF chunks)
          </span>
        )}

        {citations.length > 0 && (
          <button
            type="button"
            onClick={() => setExpanded((v) => !v)}
            className="inline-flex items-center gap-1 text-xs font-medium text-indigo-600 hover:text-indigo-800 cursor-pointer"
          >
            <BookOpen className="h-3.5 w-3.5" />
            {expanded ? 'Hide Sources' : 'View Sources'}
            {expanded ? <ChevronUp className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
          </button>
        )}
      </div>

      {expanded && citations.length > 0 && (
        <div className="mt-2.5 space-y-2">
          {citations.map((c, idx) => (
            <div
              key={`${c.materialId ?? idx}-${c.pageNumber ?? idx}`}
              className="rounded-lg border border-slate-200 bg-slate-50 p-2.5 text-xs"
            >
              <div className="flex items-center justify-between gap-2 font-medium text-slate-800">
                <span className="inline-flex items-center gap-1.5">
                  <FileText className="h-3.5 w-3.5 text-indigo-600 shrink-0" />
                  {c.title || c.documentName}
                </span>
                <div className="flex items-center gap-1.5 text-[11px] text-slate-500">
                  {c.lectureNumber && <span className="rounded bg-white px-1.5 py-0.5 border border-slate-200">Lecture {c.lectureNumber}</span>}
                  {c.pageNumber && <span className="rounded bg-white px-1.5 py-0.5 border border-slate-200">Page {c.pageNumber}</span>}
                  {c.score !== null && (
                    <span className="rounded bg-indigo-50 text-indigo-700 px-1.5 py-0.5">
                      {Math.round(c.score * 100)}% match
                    </span>
                  )}
                </div>
              </div>
              {c.excerpt && (
                <p className="mt-1.5 text-slate-600 leading-relaxed line-clamp-3">"{c.excerpt}"</p>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
