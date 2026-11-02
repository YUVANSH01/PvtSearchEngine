import React from 'react';
import { useTheme } from '../context/ThemeContext';
import { Shield, Sun, Moon, Database } from 'lucide-react';

export default function Navbar({ onGoHome, stats, onOpenStats, onOpenIngest }) {
  const { theme, toggleTheme } = useTheme();

  return (
    <header className="border-b border-slate-200 dark:border-slate-800 bg-white/80 dark:bg-slate-900/80 backdrop-blur-md sticky top-0 z-40 transition-colors">
      <div className="max-w-6xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between">
        {/* Brand Logo & Title */}
        <button
          onClick={onGoHome}
          className="flex items-center space-x-2.5 group text-left focus:outline-none"
        >
          <div className="w-9 h-9 rounded-xl bg-gradient-to-br from-teal-500 to-emerald-600 flex items-center justify-center text-white shadow-md shadow-teal-500/20 group-hover:scale-105 transition-transform">
            <Shield className="w-5 h-5" />
          </div>
          <div>
            <div className="flex items-center space-x-1.5">
              <span className="font-extrabold tracking-tight text-lg text-slate-900 dark:text-white">
                PRIVA<span className="text-teal-600 dark:text-teal-400">SEARCH</span>
              </span>
              <span className="text-[10px] uppercase font-bold tracking-wider px-1.5 py-0.5 rounded-full bg-teal-100 dark:bg-teal-950/80 text-teal-800 dark:text-teal-300 border border-teal-200 dark:border-teal-800">
                Phase 1
              </span>
            </div>
            <p className="text-[11px] text-slate-500 dark:text-slate-400 hidden sm:block">
              Custom Inverted Index &middot; TF-IDF &middot; Zero Trackers
            </p>
          </div>
        </button>

        {/* Right Action Items */}
        <div className="flex items-center space-x-2">
          {onOpenIngest && (
            <button
              onClick={onOpenIngest}
              title="Add / Ingest Document"
              className="flex items-center space-x-1.5 text-xs font-medium px-3 py-1.5 rounded-lg border border-teal-200 dark:border-teal-800/80 bg-teal-50 dark:bg-teal-950/50 text-teal-700 dark:text-teal-300 hover:bg-teal-100 dark:hover:bg-teal-900/60 transition shadow-xs"
            >
              <span className="text-sm leading-none font-bold">+</span>
              <span className="hidden sm:inline">Add Page</span>
            </button>
          )}

          {stats && (
            <button
              onClick={onOpenStats}
              title="View Index Stats"
              className="hidden sm:flex items-center space-x-1.5 text-xs font-medium px-3 py-1.5 rounded-lg border border-slate-200 dark:border-slate-700 bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300 hover:bg-slate-200 dark:hover:bg-slate-700 transition"
            >
              <Database className="w-3.5 h-3.5 text-teal-500" />
              <span>{stats.totalDocuments} Docs</span>
            </button>
          )}

          {/* Theme Toggle */}
          <button
            onClick={toggleTheme}
            className="p-2 rounded-xl text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 border border-slate-200 dark:border-slate-700/80 transition"
            title={`Switch to ${theme === 'dark' ? 'light' : 'dark'} mode`}
          >
            {theme === 'dark' ? <Sun className="w-4 h-4 text-amber-400" /> : <Moon className="w-4 h-4 text-slate-700" />}
          </button>
        </div>
      </div>
    </header>
  );
}
