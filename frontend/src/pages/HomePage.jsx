import React, { useState } from 'react';
import SearchBar from '../components/SearchBar';
import { Shield, Lock, Cpu, Database, Zap, BookOpen } from 'lucide-react';

const SAMPLE_QUERIES = [
  'java hashmap',
  'inverted index',
  'consensus raft',
  'b-trees relational',
  'virtual memory paging',
  'concurrency lock',
];

export default function HomePage({
  onSearch,
  searchMode,
  onModeChange,
  stats,
  history = [],
  onClearHistory,
  onRemoveHistoryItem,
}) {
  const [query, setQuery] = useState('');

  const handleQueryClick = (sample) => {
    setQuery(sample);
    onSearch(sample);
  };

  return (
    <div className="flex-1 flex flex-col items-center justify-center px-4 py-12 sm:py-20 max-w-4xl mx-auto w-full">
      {/* Privacy Guarantee Pill */}
      <div className="inline-flex items-center space-x-2 px-3.5 py-1.5 rounded-full border border-teal-200 dark:border-teal-800/80 bg-teal-50/80 dark:bg-teal-950/40 text-teal-800 dark:text-teal-300 text-xs font-semibold mb-6 shadow-sm">
        <Lock className="w-3.5 h-3.5 text-teal-600 dark:text-teal-400" />
        <span>Private &middot; Zero Third-Party Telemetry &middot; 100% In-Memory Index</span>
      </div>

      {/* Brand Hero Heading */}
      <div className="text-center mb-8">
        <h1 className="text-4xl sm:text-6xl font-extrabold tracking-tight text-slate-900 dark:text-white mb-3">
          PRIVA<span className="text-teal-600 dark:text-teal-400">SEARCH</span>
        </h1>
        <p className="text-slate-600 dark:text-slate-400 text-sm sm:text-base max-w-md mx-auto">
          An autonomous, privacy-first search engine built from first principles in Java & React.
        </p>
      </div>

      {/* Main Search Bar */}
      <div className="w-full max-w-2xl mb-5">
        <SearchBar
          value={query}
          onChange={setQuery}
          onSearch={onSearch}
          searchMode={searchMode}
          onModeChange={onModeChange}
          autoFocus={true}
        />
      </div>

      {/* Recent Searches (if any) */}
      {history && history.length > 0 && (
        <div className="w-full max-w-2xl mb-4 px-2">
          <div className="flex items-center justify-between text-xs text-slate-400 mb-2">
            <span className="font-medium flex items-center space-x-1">
              <span>Recent Searches</span>
              <span className="text-[10px] text-teal-600 dark:text-teal-400 font-mono">({history.length})</span>
            </span>
            {onClearHistory && (
              <button
                onClick={onClearHistory}
                className="hover:text-red-500 transition text-[11px] underline"
              >
                Clear history
              </button>
            )}
          </div>
          <div className="flex flex-wrap gap-1.5">
            {history.map((item) => (
              <span
                key={item}
                className="inline-flex items-center space-x-1.5 px-3 py-1 rounded-full border border-teal-200/60 dark:border-teal-900/60 bg-teal-50/50 dark:bg-teal-950/30 text-teal-800 dark:text-teal-300 text-xs shadow-2xs group"
              >
                <button
                  onClick={() => handleQueryClick(item)}
                  className="hover:underline font-medium"
                >
                  {item}
                </button>
                {onRemoveHistoryItem && (
                  <button
                    onClick={(e) => {
                      e.stopPropagation();
                      onRemoveHistoryItem(item);
                    }}
                    className="text-slate-400 hover:text-red-500 rounded-full p-0.5 transition"
                    title="Remove from history"
                  >
                    &times;
                  </button>
                )}
              </span>
            ))}
          </div>
        </div>
      )}

      {/* Sample Query Suggestions */}
      <div className="flex flex-wrap items-center justify-center gap-2 mb-14 text-xs">
        <span className="text-slate-400 font-medium">Try searching:</span>
        {SAMPLE_QUERIES.map((sample) => (
          <button
            key={sample}
            onClick={() => handleQueryClick(sample)}
            className="px-3 py-1 rounded-full border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900/80 text-slate-700 dark:text-slate-300 hover:border-teal-500 hover:text-teal-600 dark:hover:text-teal-400 transition shadow-xs"
          >
            {sample}
          </button>
        ))}
      </div>

      {/* Engineering Architecture Feature Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 w-full">
        <div className="p-4 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white/60 dark:bg-slate-900/40 backdrop-blur-xs">
          <div className="w-8 h-8 rounded-lg bg-teal-500/10 text-teal-600 dark:text-teal-400 flex items-center justify-center mb-3">
            <Database className="w-4 h-4" />
          </div>
          <h3 className="text-xs font-bold text-slate-900 dark:text-white uppercase tracking-wider mb-1">
            Positional Inverted Index
          </h3>
          <p className="text-xs text-slate-500 leading-relaxed">
            Custom Java postings lists with token positions and field-level term frequency tracking.
          </p>
        </div>

        <div className="p-4 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white/60 dark:bg-slate-900/40 backdrop-blur-xs">
          <div className="w-8 h-8 rounded-lg bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 flex items-center justify-center mb-3">
            <Zap className="w-4 h-4" />
          </div>
          <h3 className="text-xs font-bold text-slate-900 dark:text-white uppercase tracking-wider mb-1">
            IR Text Pipeline
          </h3>
          <p className="text-xs text-slate-500 leading-relaxed">
            Algorithmic Martin Porter 1980 stemmer, stop-word filter, and Unicode normalizer from scratch.
          </p>
        </div>

        <div className="p-4 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white/60 dark:bg-slate-900/40 backdrop-blur-xs">
          <div className="w-8 h-8 rounded-lg bg-amber-500/10 text-amber-600 dark:text-amber-400 flex items-center justify-center mb-3">
            <Cpu className="w-4 h-4" />
          </div>
          <h3 className="text-xs font-bold text-slate-900 dark:text-white uppercase tracking-wider mb-1">
            TF-IDF & BM25 Scoring
          </h3>
          <p className="text-xs text-slate-500 leading-relaxed">
            Mathematical sublinear TF scaling, smoothed IDF, and field-weighted relevance ranking.
          </p>
        </div>
      </div>
    </div>
  );
}
