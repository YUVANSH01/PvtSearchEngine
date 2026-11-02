import React, { useState, useEffect } from 'react';
import { X, Database, Layers, BookOpen, Clock, Trash2, RefreshCw, Eye, FileText, AlertTriangle } from 'lucide-react';
import { clearIndex, reloadSampleData, getAllDocuments, deleteDocument } from '../services/api';

export default function StatsModal({ stats, onClose, onRefreshStats, onViewDoc }) {
  const [documents, setDocuments] = useState([]);
  const [loadingDocs, setLoadingDocs] = useState(false);
  const [confirmClear, setConfirmClear] = useState(false);
  const [isProcessing, setIsProcessing] = useState(false);
  const [actionMessage, setActionMessage] = useState(null);

  useEffect(() => {
    loadDocs();
  }, []);

  const loadDocs = () => {
    setLoadingDocs(true);
    getAllDocuments()
      .then(data => setDocuments(data || []))
      .catch(err => console.warn('Could not fetch documents:', err))
      .finally(() => setLoadingDocs(false));
  };

  const handleClearIndex = async () => {
    if (!confirmClear) {
      setConfirmClear(true);
      return;
    }

    try {
      setIsProcessing(true);
      await clearIndex();
      setActionMessage('All indexed documents removed.');
      setConfirmClear(false);
      loadDocs();
      if (onRefreshStats) onRefreshStats();
    } catch (err) {
      setActionMessage('Failed to clear index: ' + err.message);
    } finally {
      setIsProcessing(false);
    }
  };

  const handleReloadSampleData = async () => {
    try {
      setIsProcessing(true);
      await reloadSampleData();
      setActionMessage('Sample corpus restored successfully.');
      loadDocs();
      if (onRefreshStats) onRefreshStats();
    } catch (err) {
      setActionMessage('Failed to reload samples: ' + err.message);
    } finally {
      setIsProcessing(false);
    }
  };

  const handleDeleteDoc = async (id) => {
    try {
      setIsProcessing(true);
      await deleteDocument(id);
      loadDocs();
      if (onRefreshStats) onRefreshStats();
    } catch (err) {
      setActionMessage('Failed to remove doc #' + id + ': ' + err.message);
    } finally {
      setIsProcessing(false);
    }
  };

  if (!stats) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-sm">
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl w-full max-w-xl shadow-2xl overflow-hidden max-h-[90vh] flex flex-col">
        {/* Header */}
        <div className="px-6 py-4 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between bg-slate-50/50 dark:bg-slate-800/30">
          <div className="flex items-center space-x-2">
            <div className="p-1.5 rounded-lg bg-teal-500/10 text-teal-600 dark:text-teal-400">
              <Database className="w-5 h-5" />
            </div>
            <div>
              <h3 className="font-bold text-slate-900 dark:text-white text-base">
                Inverted Index Statistics & Management
              </h3>
              <p className="text-xs text-slate-500">Live In-Memory Corpus Metrics</p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-1 rounded-lg text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 transition"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Action Message Banner */}
        {actionMessage && (
          <div className="mx-6 mt-4 p-3 rounded-xl bg-teal-50 dark:bg-teal-950/40 border border-teal-200 dark:border-teal-900 text-teal-800 dark:text-teal-200 text-xs flex items-center justify-between">
            <span>{actionMessage}</span>
            <button
              onClick={() => setActionMessage(null)}
              className="text-teal-600 dark:text-teal-400 font-bold ml-2"
            >
              &times;
            </button>
          </div>
        )}

        {/* Content */}
        <div className="p-6 space-y-4 text-sm overflow-y-auto flex-1">
          {/* Key Metrics Grid */}
          <div className="grid grid-cols-2 gap-3">
            <div className="p-3.5 rounded-xl bg-slate-50 dark:bg-slate-800/60 border border-slate-200/80 dark:border-slate-800">
              <div className="flex items-center space-x-2 text-slate-400 text-xs font-semibold uppercase mb-1">
                <Layers className="w-3.5 h-3.5 text-teal-500" />
                <span>Documents (N)</span>
              </div>
              <span className="text-2xl font-bold font-mono text-slate-900 dark:text-white">
                {stats.totalDocuments}
              </span>
            </div>

            <div className="p-3.5 rounded-xl bg-slate-50 dark:bg-slate-800/60 border border-slate-200/80 dark:border-slate-800">
              <div className="flex items-center space-x-2 text-slate-400 text-xs font-semibold uppercase mb-1">
                <BookOpen className="w-3.5 h-3.5 text-teal-500" />
                <span>Unique Terms</span>
              </div>
              <span className="text-2xl font-bold font-mono text-slate-900 dark:text-white">
                {stats.vocabularySize}
              </span>
            </div>
          </div>

          {/* Detailed IR Stats */}
          <div className="p-3.5 rounded-xl bg-slate-50 dark:bg-slate-800/60 border border-slate-200/80 dark:border-slate-800 space-y-2">
            <div className="flex justify-between items-center text-xs">
              <span className="text-slate-500">Total Indexed Tokens:</span>
              <span className="font-mono font-semibold text-slate-800 dark:text-slate-200">
                {stats.totalTokens.toLocaleString()}
              </span>
            </div>

            <div className="flex justify-between items-center text-xs">
              <span className="text-slate-500">Avg Document Length (avgdl):</span>
              <span className="font-mono font-semibold text-teal-600 dark:text-teal-400">
                {stats.averageDocumentLength.toFixed(1)} tokens
              </span>
            </div>

            <div className="flex justify-between items-center text-xs">
              <span className="text-slate-500">Data Structure:</span>
              <span className="font-semibold text-slate-700 dark:text-slate-300">
                Positional Inverted Index
              </span>
            </div>
          </div>

          {/* Corpus Management Actions */}
          <div className="p-3.5 rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50/50 dark:bg-slate-800/30 flex flex-wrap items-center justify-between gap-2">
            <div>
              <span className="text-xs font-semibold text-slate-800 dark:text-slate-200 block">
                Corpus Lifecycle
              </span>
              <span className="text-[11px] text-slate-500">
                Reset or restore sample documents in memory.
              </span>
            </div>
            <div className="flex items-center space-x-2">
              <button
                onClick={handleReloadSampleData}
                disabled={isProcessing}
                className="px-3 py-1.5 rounded-xl text-xs font-semibold bg-teal-50 dark:bg-teal-950/40 text-teal-700 dark:text-teal-300 border border-teal-200 dark:border-teal-800 hover:bg-teal-100 transition inline-flex items-center space-x-1"
              >
                <RefreshCw className="w-3.5 h-3.5" />
                <span>Reload Samples</span>
              </button>

              <button
                onClick={handleClearIndex}
                disabled={isProcessing}
                className={`px-3 py-1.5 rounded-xl text-xs font-semibold border transition inline-flex items-center space-x-1 ${
                  confirmClear
                    ? 'bg-red-600 text-white border-red-600 animate-pulse'
                    : 'text-red-600 dark:text-red-400 border-red-200 dark:border-red-900/60 hover:bg-red-50 dark:hover:bg-red-950/40'
                }`}
              >
                <Trash2 className="w-3.5 h-3.5" />
                <span>{confirmClear ? 'Confirm Wipe?' : 'Clear Index'}</span>
              </button>
            </div>
          </div>

          {/* Indexed Documents Browser */}
          <div>
            <div className="flex items-center justify-between mb-2">
              <span className="text-xs font-bold uppercase tracking-wider text-slate-500">
                Indexed Documents ({documents.length})
              </span>
              <button
                onClick={loadDocs}
                className="text-[11px] text-teal-600 dark:text-teal-400 hover:underline inline-flex items-center space-x-1"
              >
                <RefreshCw className="w-3 h-3" />
                <span>Refresh List</span>
              </button>
            </div>

            {loadingDocs ? (
              <div className="py-6 text-center text-xs text-slate-400">Loading documents...</div>
            ) : documents.length === 0 ? (
              <div className="py-6 text-center text-xs text-slate-400 bg-slate-50 dark:bg-slate-800/40 rounded-xl border border-dashed border-slate-200 dark:border-slate-800">
                Index is empty. Click "Reload Samples" or ingest custom text.
              </div>
            ) : (
              <div className="space-y-1.5 max-h-48 overflow-y-auto pr-1">
                {documents.map((doc) => (
                  <div
                    key={doc.id}
                    className="p-2.5 rounded-xl bg-slate-50/80 dark:bg-slate-800/40 border border-slate-200/80 dark:border-slate-800/80 flex items-center justify-between text-xs hover:border-teal-400/50 transition group"
                  >
                    <div className="min-w-0 flex-1 mr-3">
                      <div className="flex items-center space-x-2">
                        <span className="font-mono text-[10px] px-1.5 py-0.5 rounded bg-slate-200 dark:bg-slate-700 text-slate-600 dark:text-slate-300 font-semibold">
                          #{doc.id}
                        </span>
                        <span className="font-semibold text-slate-800 dark:text-slate-200 truncate">
                          {doc.title}
                        </span>
                      </div>
                      <div className="text-[11px] text-slate-400 mt-0.5 truncate">
                        {doc.domain} &middot; {doc.docLength} tokens
                      </div>
                    </div>

                    <div className="flex items-center space-x-1.5">
                      {onViewDoc && (
                        <button
                          onClick={() => onViewDoc(doc.id)}
                          className="p-1 rounded text-slate-400 hover:text-teal-600 transition"
                          title="View Document"
                        >
                          <Eye className="w-3.5 h-3.5" />
                        </button>
                      )}
                      <button
                        onClick={() => handleDeleteDoc(doc.id)}
                        disabled={isProcessing}
                        className="p-1 rounded text-slate-400 hover:text-red-500 transition"
                        title="Delete Document"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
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

