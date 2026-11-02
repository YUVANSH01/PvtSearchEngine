import React, { useEffect, useRef } from 'react';
import { Search, X } from 'lucide-react';

export default function SearchBar({
  value,
  onChange,
  onSearch,
  searchMode = 'tfidf',
  onModeChange,
  compact = false,
  autoFocus = false
}) {
  const inputRef = useRef(null);

  useEffect(() => {
    const handleKeyDown = (e) => {
      // Shortcut: press '/' to focus search input if not already focused
      if (e.key === '/' && document.activeElement !== inputRef.current) {
        e.preventDefault();
        inputRef.current?.focus();
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, []);

  const handleSubmit = (e) => {
    e.preventDefault();
    if (value.trim()) {
      onSearch(value.trim());
    }
  };

  const handleClear = () => {
    onChange('');
    inputRef.current?.focus();
  };

  return (
    <form onSubmit={handleSubmit} className="w-full">
      <div
        className={`relative flex items-center rounded-2xl transition-all duration-200 border bg-white dark:bg-slate-900 ${
          compact
            ? 'border-slate-200 dark:border-slate-800 shadow-sm focus-within:ring-2 focus-within:ring-teal-500/30 focus-within:border-teal-500'
            : 'border-slate-300 dark:border-slate-700/80 shadow-lg shadow-slate-200/50 dark:shadow-none focus-within:ring-4 focus-within:ring-teal-500/20 focus-within:border-teal-500'
        }`}
      >
        <div className="pl-4 text-slate-400 dark:text-slate-500 pointer-events-none">
          <Search className={compact ? "w-4 h-4" : "w-5 h-5 text-teal-500"} />
        </div>

        <input
          ref={inputRef}
          type="text"
          value={value}
          onChange={(e) => onChange(e.target.value)}
          placeholder="Search private knowledge base (e.g. java hashmap, b-trees, inverted index)..."
          autoFocus={autoFocus}
          className={`w-full bg-transparent text-slate-900 dark:text-white placeholder-slate-400 dark:placeholder-slate-500 focus:outline-none px-3 font-normal ${
            compact ? 'py-2.5 text-sm' : 'py-3.5 text-base'
          }`}
        />

        {value && (
          <button
            type="button"
            onClick={handleClear}
            className="p-1.5 mr-1 text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 rounded-lg"
          >
            <X className="w-4 h-4" />
          </button>
        )}

        {/* Search Mode selector */}
        {onModeChange && (
          <div className="pr-2 pl-1 border-l border-slate-200 dark:border-slate-800 my-2">
            <select
              value={searchMode}
              onChange={(e) => onModeChange(e.target.value)}
              className="bg-transparent text-xs font-semibold text-slate-600 dark:text-slate-300 focus:outline-none cursor-pointer pr-1"
              title="Select Ranking Algorithm"
            >
              <option value="tfidf" className="dark:bg-slate-900">TF-IDF</option>
              <option value="bm25" className="dark:bg-slate-900">BM25</option>
            </select>
          </div>
        )}

        {/* Submit button */}
        <div className="pr-2">
          <button
            type="submit"
            className={`font-medium rounded-xl text-white bg-teal-600 hover:bg-teal-700 active:bg-teal-800 transition shadow-sm ${
              compact ? 'px-3 py-1.5 text-xs' : 'px-5 py-2 text-sm'
            }`}
          >
            Search
          </button>
        </div>
      </div>
    </form>
  );
}
