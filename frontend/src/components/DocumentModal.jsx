import React, { useEffect, useState } from 'react';
import { X, FileText, ExternalLink, Hash, Trash2, AlertTriangle } from 'lucide-react';
import { getDocumentById, deleteDocument } from '../services/api';

export default function DocumentModal({ docId, onClose, onDocumentDeleted }) {
  const [doc, setDoc] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [isDeleting, setIsDeleting] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);

  useEffect(() => {
    if (!docId) return;
    setLoading(true);
    setConfirmDelete(false);
    getDocumentById(docId)
      .then(data => {
        setDoc(data);
        setError(null);
      })
      .catch(err => {
        setError(err.message);
      })
      .finally(() => setLoading(false));
  }, [docId]);

  const handleDelete = async () => {
    if (!confirmDelete) {
      setConfirmDelete(true);
      return;
    }

    try {
      setIsDeleting(true);
      await deleteDocument(docId);
      if (onDocumentDeleted) {
        onDocumentDeleted(docId);
      }
      onClose();
    } catch (err) {
      setError(err.message || 'Failed to remove document from index.');
      setIsDeleting(false);
    }
  };

  if (!docId) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-sm">
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl w-full max-w-2xl shadow-2xl overflow-hidden max-h-[85vh] flex flex-col">
        {/* Header */}
        <div className="px-6 py-4 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between bg-slate-50/50 dark:bg-slate-800/30">
          <div className="flex items-center space-x-2">
            <div className="p-1.5 rounded-lg bg-teal-500/10 text-teal-600 dark:text-teal-400">
              <FileText className="w-5 h-5" />
            </div>
            <div>
              <h3 className="font-bold text-slate-900 dark:text-white text-base">
                Indexed Document Details
              </h3>
              <p className="text-xs text-slate-500">Document #{docId} &middot; Metadata & Raw Text</p>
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
        <div className="p-6 overflow-y-auto space-y-4 text-sm flex-1">
          {loading ? (
            <div className="flex justify-center py-12">
              <div className="w-8 h-8 border-3 border-teal-500 border-t-transparent rounded-full animate-spin"></div>
            </div>
          ) : error ? (
            <div className="text-red-500 p-4 bg-red-50 dark:bg-red-950/40 rounded-xl border border-red-200 dark:border-red-900 text-xs">
              {error}
            </div>
          ) : doc ? (
            <>
              {/* Document Header */}
              <div>
                <span className="text-xs font-semibold text-teal-600 dark:text-teal-400">{doc.domain}</span>
                <h2 className="text-xl font-bold text-slate-900 dark:text-white mt-0.5">{doc.title}</h2>
                <div className="flex items-center space-x-2 mt-1">
                  <a
                    href={doc.url}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="text-xs text-slate-500 hover:text-teal-600 flex items-center space-x-1 underline"
                  >
                    <span>{doc.url}</span>
                    <ExternalLink className="w-3 h-3" />
                  </a>
                </div>
              </div>

              {/* Badges */}
              <div className="flex flex-wrap gap-2 text-xs">
                <span className="px-2.5 py-1 rounded-lg bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300 font-mono">
                  Length: <span className="font-semibold text-teal-600 dark:text-teal-400">{doc.docLength} tokens</span>
                </span>
                <span className="px-2.5 py-1 rounded-lg bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300">
                  Domain: {doc.domain}
                </span>
              </div>

              {/* Headings */}
              {doc.headings && (
                <div className="p-3.5 rounded-xl bg-slate-50 dark:bg-slate-800/40 border border-slate-200/80 dark:border-slate-800">
                  <span className="text-xs font-bold uppercase tracking-wider text-slate-500 block mb-1">
                    Extracted Headings
                  </span>
                  <p className="text-xs text-slate-700 dark:text-slate-300 font-medium">
                    {doc.headings}
                  </p>
                </div>
              )}

              {/* Description */}
              {doc.description && (
                <div className="p-3.5 rounded-xl bg-slate-50 dark:bg-slate-800/40 border border-slate-200/80 dark:border-slate-800">
                  <span className="text-xs font-bold uppercase tracking-wider text-slate-500 block mb-1">
                    Meta Description
                  </span>
                  <p className="text-xs text-slate-700 dark:text-slate-300">
                    {doc.description}
                  </p>
                </div>
              )}

              {/* Body Content */}
              <div>
                <span className="text-xs font-bold uppercase tracking-wider text-slate-500 block mb-1.5">
                  Clean Extracted Text
                </span>
                <div className="p-4 rounded-xl bg-slate-50 dark:bg-slate-800/40 border border-slate-200/80 dark:border-slate-800 text-xs text-slate-700 dark:text-slate-300 leading-relaxed max-h-60 overflow-y-auto whitespace-pre-wrap">
                  {doc.content}
                </div>
              </div>
            </>
          ) : null}
        </div>

        {/* Footer */}
        <div className="px-6 py-3 border-t border-slate-200 dark:border-slate-800 bg-slate-50/50 dark:bg-slate-800/30 flex items-center justify-between">
          <div>
            {doc && (
              <button
                onClick={handleDelete}
                disabled={isDeleting}
                className={`px-3 py-1.5 rounded-xl text-xs font-semibold inline-flex items-center space-x-1.5 transition ${
                  confirmDelete
                    ? 'bg-red-600 text-white hover:bg-red-700 animate-pulse'
                    : 'text-red-600 dark:text-red-400 hover:bg-red-50 dark:hover:bg-red-950/40'
                }`}
              >
                <Trash2 className="w-3.5 h-3.5" />
                <span>{confirmDelete ? 'Confirm Delete from Index?' : 'Delete Document'}</span>
              </button>
            )}
            {confirmDelete && (
              <button
                onClick={() => setConfirmDelete(false)}
                className="ml-2 text-xs text-slate-400 hover:text-slate-600 dark:hover:text-slate-200"
              >
                Cancel
              </button>
            )}
          </div>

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
