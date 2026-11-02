import React from 'react';
import { X, Cpu, CheckCircle, Hash } from 'lucide-react';

export default function InternalsModal({ internals, selectedResult, onClose }) {
  if (!internals) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-sm animate-fade-in">
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl w-full max-w-xl shadow-2xl overflow-hidden">
        {/* Header */}
        <div className="px-6 py-4 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between bg-slate-50/50 dark:bg-slate-800/30">
          <div className="flex items-center space-x-2">
            <div className="p-1.5 rounded-lg bg-teal-500/10 text-teal-600 dark:text-teal-400">
              <Cpu className="w-5 h-5" />
            </div>
            <div>
              <h3 className="font-bold text-slate-900 dark:text-white text-base">
                Search Engine Internals
              </h3>
              <p className="text-xs text-slate-500">Live Mathematical Diagnostics & IR Pipeline</p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-1 rounded-lg text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 transition"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Content */}
        <div className="p-6 space-y-4 max-h-[75vh] overflow-y-auto font-sans text-sm">
          {/* Query & Pipeline */}
          <div className="grid grid-cols-2 gap-3">
            <div className="p-3 rounded-xl bg-slate-50 dark:bg-slate-800/60 border border-slate-200/80 dark:border-slate-800">
              <span className="text-[11px] font-semibold text-slate-400 uppercase tracking-wider block mb-1">
                Raw User Query
              </span>
              <span className="font-mono text-xs text-slate-800 dark:text-slate-200 font-semibold">
                "{internals.rawQuery}"
              </span>
            </div>

            <div className="p-3 rounded-xl bg-slate-50 dark:bg-slate-800/60 border border-slate-200/80 dark:border-slate-800">
              <span className="text-[11px] font-semibold text-slate-400 uppercase tracking-wider block mb-1">
                Processed Terms (Stemmed)
              </span>
              <div className="flex flex-wrap gap-1">
                {internals.parsedTerms?.map((t, i) => (
                  <span
                    key={i}
                    className="px-1.5 py-0.5 rounded text-[11px] font-mono bg-teal-100/70 dark:bg-teal-950 text-teal-800 dark:text-teal-300 font-medium"
                  >
                    {t}
                  </span>
                ))}
              </div>
            </div>
          </div>

          {/* Engine Mechanics */}
          <div className="p-4 rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50/50 dark:bg-slate-800/30 space-y-2.5">
            <div className="flex items-center justify-between text-xs">
              <span className="text-slate-500">Retrieval Mechanism:</span>
              <span className="font-semibold text-teal-600 dark:text-teal-400">
                {internals.retrievalMethod}
              </span>
            </div>
            <div className="flex items-center justify-between text-xs">
              <span className="text-slate-500">Ranking Strategy:</span>
              <span className="font-semibold text-slate-800 dark:text-slate-200">
                {internals.rankingAlgorithm}
              </span>
            </div>
            <div className="flex items-center justify-between text-xs">
              <span className="text-slate-500">Candidate Documents Intersected:</span>
              <span className="font-mono font-semibold text-slate-800 dark:text-slate-200">
                {internals.candidateDocumentsCount} docs
              </span>
            </div>
            <div className="flex items-center justify-between text-xs">
              <span className="text-slate-500">Total Pipeline Latency:</span>
              <span className="font-mono font-semibold text-emerald-600 dark:text-emerald-400">
                {internals.executionTimeMs} ms
              </span>
            </div>
          </div>

          {/* Selected Document Breakdown */}
          {selectedResult && (
            <div className="space-y-2">
              <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500 flex items-center space-x-1.5">
                <Hash className="w-3.5 h-3.5 text-teal-500" />
                <span>Document #{selectedResult.id} Score Breakdown</span>
              </h4>

              <div className="p-3.5 rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 shadow-sm space-y-2">
                <div className="flex items-center justify-between border-b border-slate-100 dark:border-slate-800 pb-2">
                  <span className="text-xs text-slate-600 dark:text-slate-400">Total Relevance Score:</span>
                  <span className="font-mono font-bold text-teal-600 dark:text-teal-400">
                    {selectedResult.score.toFixed(4)}
                  </span>
                </div>

                <div className="pt-1">
                  <span className="text-[11px] text-slate-400 block mb-1 font-semibold">
                    Individual Term Contributions:
                  </span>
                  {selectedResult.termScores && Object.keys(selectedResult.termScores).length > 0 ? (
                    <div className="space-y-1.5">
                      {Object.entries(selectedResult.termScores).map(([term, termScore]) => (
                        <div
                          key={term}
                          className="flex items-center justify-between text-xs font-mono bg-slate-50 dark:bg-slate-800 px-2.5 py-1 rounded-md"
                        >
                          <span className="text-teal-700 dark:text-teal-300">{term}</span>
                          <span className="text-slate-700 dark:text-slate-300 font-semibold">
                            +{termScore.toFixed(4)}
                          </span>
                        </div>
                      ))}
                    </div>
                  ) : (
                    <p className="text-xs text-slate-400 italic">Direct match contribution</p>
                  )}
                </div>
              </div>
            </div>
          )}

          {/* No fake data badge */}
          <div className="flex items-center space-x-2 text-[11px] text-slate-400 pt-1">
            <CheckCircle className="w-3.5 h-3.5 text-teal-500 flex-shrink-0" />
            <span>Calculated live from inverted index term frequencies & inverse document frequencies.</span>
          </div>
        </div>

        {/* Footer */}
        <div className="px-6 py-3 border-t border-slate-200 dark:border-slate-800 bg-slate-50/50 dark:bg-slate-800/30 flex justify-end">
          <button
            onClick={onClose}
            className="px-4 py-1.5 rounded-xl text-xs font-semibold bg-slate-200 dark:bg-slate-800 text-slate-700 dark:text-slate-200 hover:bg-slate-300 dark:hover:bg-slate-700 transition"
          >
            Close
          </button>
        </div>
      </div>
    </div>
  );
}
