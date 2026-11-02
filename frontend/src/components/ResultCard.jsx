import React from 'react';
import { ExternalLink, Cpu, FileText } from 'lucide-react';

export default function ResultCard({ result, onInspectInternals, onViewDoc }) {
  return (
    <article className="p-5 rounded-2xl border border-slate-200 dark:border-slate-800/80 bg-white dark:bg-slate-900/60 shadow-sm hover:shadow-md hover:border-teal-500/30 dark:hover:border-teal-500/30 transition duration-150">
      {/* URL & Domain Breadcrumb */}
      <div className="flex items-center space-x-2 text-xs text-slate-500 dark:text-slate-400 mb-1.5">
        <span className="font-semibold text-teal-700 dark:text-teal-400">{result.domain}</span>
        <span>&rsaquo;</span>
        <span className="truncate max-w-xs sm:max-w-md font-mono text-[11px] text-slate-400 dark:text-slate-500">
          {result.url}
        </span>
      </div>

      {/* Result Title */}
      <h2 className="text-lg sm:text-xl font-bold text-slate-900 dark:text-white mb-2 leading-snug">
        <button
          onClick={() => onViewDoc(result.id)}
          className="text-left hover:text-teal-600 dark:hover:text-teal-400 hover:underline transition"
        >
          {result.title}
        </button>
      </h2>

      {/* Dynamic Snippet with highlighted query terms */}
      <div
        className="text-sm text-slate-600 dark:text-slate-300 leading-relaxed mb-3.5"
        dangerouslySetInnerHTML={{ __html: result.snippet }}
      />

      {/* Footer / Relevance Metadata */}
      <div className="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-slate-100 dark:border-slate-800 text-xs">
        <div className="flex items-center space-x-2">
          {/* Real Score Badge */}
          <span className="px-2 py-0.5 rounded-md font-mono font-medium text-[11px] bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300 border border-slate-200 dark:border-slate-700">
            Relevance: <span className="font-semibold text-teal-600 dark:text-teal-400">{result.score.toFixed(3)}</span>
          </span>

          {/* Matched Terms */}
          {result.matchedTerms && result.matchedTerms.length > 0 && (
            <div className="hidden sm:flex items-center space-x-1 text-slate-500">
              <span className="text-[11px]">Matched:</span>
              {result.matchedTerms.map((term, i) => (
                <span
                  key={i}
                  className="px-1.5 py-0.5 rounded text-[10px] font-mono bg-teal-50 dark:bg-teal-950/50 text-teal-700 dark:text-teal-300 border border-teal-200/50 dark:border-teal-800/50"
                >
                  {term}
                </span>
              ))}
            </div>
          )}
        </div>

        {/* Action Buttons */}
        <div className="flex items-center space-x-2">
          <button
            onClick={() => onInspectInternals(result)}
            className="flex items-center space-x-1 text-slate-600 dark:text-slate-400 hover:text-teal-600 dark:hover:text-teal-400 font-medium px-2 py-1 rounded hover:bg-slate-100 dark:hover:bg-slate-800 transition text-[11px]"
            title="Inspect Search Engine Internals & Math breakdown"
          >
            <Cpu className="w-3.5 h-3.5 text-teal-500" />
            <span>Internals</span>
          </button>

          <button
            onClick={() => onViewDoc(result.id)}
            className="flex items-center space-x-1 text-slate-600 dark:text-slate-400 hover:text-teal-600 dark:hover:text-teal-400 font-medium px-2 py-1 rounded hover:bg-slate-100 dark:hover:bg-slate-800 transition text-[11px]"
            title="View Full Document Metadata"
          >
            <FileText className="w-3.5 h-3.5 text-slate-400" />
            <span>Document</span>
          </button>

          <a
            href={result.url}
            target="_blank"
            rel="noopener noreferrer"
            className="p-1 text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 transition"
            title="Open Original URL"
          >
            <ExternalLink className="w-3.5 h-3.5" />
          </a>
        </div>
      </div>
    </article>
  );
}
