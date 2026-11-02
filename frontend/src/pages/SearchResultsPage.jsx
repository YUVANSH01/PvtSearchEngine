import React, { useState } from 'react';
import SearchBar from '../components/SearchBar';
import ResultCard from '../components/ResultCard';
import { Cpu, AlertCircle, Clock, Zap, ChevronLeft, ChevronRight } from 'lucide-react';

export default function SearchResultsPage({
  query,
  response,
  loading,
  error,
  onSearch,
  onPageChange,
  searchMode,
  onModeChange,
  onInspectInternals,
  onViewDoc
}) {
  const [searchInput, setSearchInput] = useState(query);

  const handleNewSearch = (newQuery) => {
    setSearchInput(newQuery);
    onSearch(newQuery);
  };

  const currentPage = response?.page || 1;
  const pageSize = response?.size || 10;
  const totalResults = response?.totalResults || 0;
  const totalPages = Math.max(1, Math.ceil(totalResults / pageSize));

  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 py-6 w-full flex-1">
      {/* Top Search Bar */}
      <div className="mb-6">
        <SearchBar
          value={searchInput}
          onChange={setSearchInput}
          onSearch={handleNewSearch}
          searchMode={searchMode}
          onModeChange={onModeChange}
          compact={true}
        />
      </div>

      {/* Loading state */}
      {loading && (
        <div className="py-16 flex flex-col items-center justify-center space-y-3">
          <div className="w-9 h-9 border-3 border-teal-500 border-t-transparent rounded-full animate-spin" />
          <p className="text-xs text-slate-500">Querying inverted index & calculating relevance scores...</p>
        </div>
      )}

      {/* Error state */}
      {error && !loading && (
        <div className="p-5 rounded-2xl bg-red-50 dark:bg-red-950/40 border border-red-200 dark:border-red-900 text-red-700 dark:text-red-300 flex items-start space-x-3 mb-6">
          <AlertCircle className="w-5 h-5 flex-shrink-0 mt-0.5" />
          <div>
            <h4 className="text-sm font-semibold">Search Request Failed</h4>
            <p className="text-xs mt-0.5">{error}</p>
          </div>
        </div>
      )}

      {/* Results Header & Diagnostics Summary */}
      {response && !loading && (
        <>
          <div className="flex flex-wrap items-center justify-between gap-3 pb-4 mb-4 border-b border-slate-200 dark:border-slate-800 text-xs text-slate-500">
            <div className="flex items-center space-x-2">
              <span className="font-semibold text-slate-700 dark:text-slate-300">
                About {response.totalResults} results
              </span>
              <span>&middot;</span>
              <span className="flex items-center space-x-1 font-mono text-emerald-600 dark:text-emerald-400">
                <Clock className="w-3.5 h-3.5" />
                <span>{response.executionTimeMs} ms</span>
              </span>
              <span>&middot;</span>
              <span className="uppercase tracking-wider font-semibold text-[10px] text-teal-600 dark:text-teal-400">
                {response.searchMode} Mode
              </span>
            </div>

            {response.internals && (
              <button
                onClick={() => onInspectInternals(response.results[0] || null)}
                className="inline-flex items-center space-x-1 px-2.5 py-1 rounded-lg border border-teal-200 dark:border-teal-800 bg-teal-50 dark:bg-teal-950/40 text-teal-700 dark:text-teal-300 hover:bg-teal-100 dark:hover:bg-teal-900/60 font-medium transition"
              >
                <Cpu className="w-3.5 h-3.5 text-teal-500" />
                <span>Inspect Query Internals</span>
              </button>
            )}
          </div>

          {/* Top 'Did You Mean' Fallback Banner */}
          {response.didYouMean && response.results && response.results.length > 0 && (
            <div className="mb-4 px-4 py-2.5 rounded-xl bg-amber-50 dark:bg-amber-950/30 border border-amber-200/80 dark:border-amber-900/40 text-xs flex items-center space-x-2 text-slate-700 dark:text-slate-300">
              <span className="text-amber-700 dark:text-amber-400 font-semibold">Fuzzy match:</span>
              <span>Showing results for</span>
              <button
                onClick={() => handleNewSearch(response.didYouMean)}
                className="font-bold text-teal-600 dark:text-teal-400 hover:underline"
              >
                "{response.didYouMean}"
              </button>
              <span className="text-slate-400 text-[11px]">(edit distance &le; 2)</span>
            </div>
          )}

          {/* Result Cards List */}
          {response.results && response.results.length > 0 ? (
            <div className="space-y-4">
              {response.results.map((result) => (
                <ResultCard
                  key={result.id}
                  result={result}
                  onInspectInternals={() => onInspectInternals(result)}
                  onViewDoc={onViewDoc}
                />
              ))}

              {/* Pagination Bar */}
              {totalPages > 1 && (
                <div className="pt-6 pb-2 flex items-center justify-between border-t border-slate-200 dark:border-slate-800 text-xs">
                  <div className="text-slate-400 font-medium">
                    Page <span className="font-semibold text-slate-700 dark:text-slate-200">{currentPage}</span> of{' '}
                    <span className="font-semibold text-slate-700 dark:text-slate-200">{totalPages}</span>
                  </div>

                  <div className="flex items-center space-x-2">
                    <button
                      onClick={() => onPageChange && onPageChange(currentPage - 1)}
                      disabled={currentPage <= 1}
                      className="px-3 py-1.5 rounded-lg border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-300 disabled:opacity-40 disabled:cursor-not-allowed hover:border-teal-500 hover:text-teal-600 dark:hover:text-teal-400 transition inline-flex items-center space-x-1"
                    >
                      <ChevronLeft className="w-3.5 h-3.5" />
                      <span>Previous</span>
                    </button>

                    {Array.from({ length: totalPages }, (_, i) => i + 1).map((pg) => (
                      <button
                        key={pg}
                        onClick={() => onPageChange && onPageChange(pg)}
                        className={`w-7 h-7 rounded-lg font-mono font-semibold transition ${
                          pg === currentPage
                            ? 'bg-teal-600 text-white shadow-xs'
                            : 'border border-slate-200 dark:border-slate-800 text-slate-600 dark:text-slate-400 hover:border-teal-500'
                        }`}
                      >
                        {pg}
                      </button>
                    ))}

                    <button
                      onClick={() => onPageChange && onPageChange(currentPage + 1)}
                      disabled={currentPage >= totalPages}
                      className="px-3 py-1.5 rounded-lg border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-300 disabled:opacity-40 disabled:cursor-not-allowed hover:border-teal-500 hover:text-teal-600 dark:hover:text-teal-400 transition inline-flex items-center space-x-1"
                    >
                      <span>Next</span>
                      <ChevronRight className="w-3.5 h-3.5" />
                    </button>
                  </div>
                </div>
              )}
            </div>
          ) : (
            <div className="py-16 text-center">
              <div className="w-12 h-12 rounded-2xl bg-slate-100 dark:bg-slate-800 flex items-center justify-center mx-auto mb-3 text-slate-400">
                <AlertCircle className="w-6 h-6" />
              </div>
              <h3 className="text-base font-bold text-slate-800 dark:text-slate-200 mb-1">
                No matching documents found
              </h3>
              <p className="text-xs text-slate-500 max-w-sm mx-auto mb-4 leading-relaxed">
                No indexed documents contained terms for "{response.query || query}".
                {response.internals?.scoringStrategy && (
                  <span className="block mt-1 text-[11px] text-slate-400">
                    Diagnostics: {response.internals.scoringStrategy}
                  </span>
                )}
              </p>

              {/* Did you mean suggestion */}
              {response.didYouMean && (
                <div className="inline-flex items-center space-x-1.5 px-3 py-1.5 rounded-xl bg-amber-50 dark:bg-amber-950/40 border border-amber-200 dark:border-amber-900/60 text-xs">
                  <span className="text-slate-500">Did you mean:</span>
                  <button
                    onClick={() => handleNewSearch(response.didYouMean)}
                    className="font-semibold text-teal-600 dark:text-teal-400 hover:underline"
                  >
                    {response.didYouMean}
                  </button>
                </div>
              )}
            </div>
          )}
        </>
      )}
    </div>
  );
}
