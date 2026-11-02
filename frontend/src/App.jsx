import React, { useState, useEffect } from 'react';
import Navbar from './components/Navbar';
import HomePage from './pages/HomePage';
import SearchResultsPage from './pages/SearchResultsPage';
import InternalsModal from './components/InternalsModal';
import DocumentModal from './components/DocumentModal';
import StatsModal from './components/StatsModal';
import IngestModal from './components/IngestModal';
import { searchDocuments, getIndexStats } from './services/api';

export default function App() {
  const [view, setView] = useState('home'); // 'home' | 'results'
  const [query, setQuery] = useState('');
  const [searchMode, setSearchMode] = useState('tfidf');
  const [response, setResponse] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  // Modals state
  const [stats, setStats] = useState(null);
  const [statsModalOpen, setStatsModalOpen] = useState(false);
  const [ingestModalOpen, setIngestModalOpen] = useState(false);
  const [internalsModalOpen, setInternalsModalOpen] = useState(false);
  const [selectedResultForInternals, setSelectedResultForInternals] = useState(null);
  const [selectedDocId, setSelectedDocId] = useState(null);

  // Search history state persisted in localStorage
  const [searchHistory, setSearchHistory] = useState(() => {
    try {
      const saved = localStorage.getItem('privasearch_history');
      return saved ? JSON.parse(saved) : [];
    } catch {
      return [];
    }
  });

  // Load index statistics on mount
  useEffect(() => {
    fetchStats();
  }, []);

  const saveToHistory = (newQuery) => {
    setSearchHistory(prev => {
      const filtered = prev.filter(item => item.toLowerCase() !== newQuery.toLowerCase());
      const updated = [newQuery, ...filtered].slice(0, 10);
      try {
        localStorage.setItem('privasearch_history', JSON.stringify(updated));
      } catch (err) {
        console.warn('Could not save history to localStorage:', err);
      }
      return updated;
    });
  };

  const clearHistory = () => {
    setSearchHistory([]);
    try {
      localStorage.removeItem('privasearch_history');
    } catch (err) {
      console.warn('Could not clear history:', err);
    }
  };

  const removeHistoryItem = (itemToRemove) => {
    setSearchHistory(prev => {
      const updated = prev.filter(item => item !== itemToRemove);
      try {
        localStorage.setItem('privasearch_history', JSON.stringify(updated));
      } catch (err) {
        console.warn('Could not save updated history:', err);
      }
      return updated;
    });
  };

  const fetchStats = () => {
    getIndexStats()
      .then(data => setStats(data))
      .catch(err => console.warn('Could not load stats yet:', err));
  };

  const handleSearch = (newQuery, modeOverride, page = 1) => {
    const q = newQuery.trim();
    if (!q) return;

    saveToHistory(q);
    const activeMode = modeOverride || searchMode;
    setQuery(q);
    setView('results');
    setLoading(true);
    setError(null);

    searchDocuments(q, activeMode, page, 10)
      .then(data => {
        setResponse(data);
        setError(null);
      })
      .catch(err => {
        setError(err.message);
        setResponse(null);
      })
      .finally(() => {
        setLoading(false);
        fetchStats();
      });
  };

  const handlePageChange = (newPage) => {
    if (query) {
      handleSearch(query, searchMode, newPage);
    }
  };

  const handleModeChange = (newMode) => {
    setSearchMode(newMode);
    if (view === 'results' && query) {
      handleSearch(query, newMode, 1);
    }
  };

  const handleInspectInternals = (result) => {
    setSelectedResultForInternals(result);
    setInternalsModalOpen(true);
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50 dark:bg-slate-950 text-slate-900 dark:text-slate-100 transition-colors">
      <Navbar
        onGoHome={() => setView('home')}
        stats={stats}
        onOpenStats={() => setStatsModalOpen(true)}
        onOpenIngest={() => setIngestModalOpen(true)}
      />

      <main className="flex-1 flex flex-col">
        {view === 'home' ? (
          <HomePage
            onSearch={handleSearch}
            searchMode={searchMode}
            onModeChange={handleModeChange}
            stats={stats}
            history={searchHistory}
            onClearHistory={clearHistory}
            onRemoveHistoryItem={removeHistoryItem}
          />
        ) : (
          <SearchResultsPage
            query={query}
            response={response}
            loading={loading}
            error={error}
            onSearch={handleSearch}
            onPageChange={handlePageChange}
            searchMode={searchMode}
            onModeChange={handleModeChange}
            onInspectInternals={handleInspectInternals}
            onViewDoc={(id) => setSelectedDocId(id)}
          />
        )}
      </main>

      {/* Footer */}
      <footer className="border-t border-slate-200 dark:border-slate-800/80 py-4 px-6 text-center text-xs text-slate-400 dark:text-slate-500">
        <p>Privasearch &mdash; Custom Inverted Index &middot; Positional Postings &middot; TF-IDF / BM25 Ranking &middot; Zero Tracking</p>
      </footer>

      {/* Ingest Document Modal */}
      <IngestModal
        isOpen={ingestModalOpen}
        onClose={() => setIngestModalOpen(false)}
        onIngested={() => {
          fetchStats();
          if (view === 'results' && query) {
            handleSearch(query);
          }
        }}
      />

      {/* Internals Modal */}
      {internalsModalOpen && response?.internals && (
        <InternalsModal
          internals={response.internals}
          selectedResult={selectedResultForInternals}
          onClose={() => setInternalsModalOpen(false)}
        />
      )}

      {/* Document Details Modal */}
      {selectedDocId && (
        <DocumentModal
          docId={selectedDocId}
          onClose={() => setSelectedDocId(null)}
          onDocumentDeleted={() => {
            fetchStats();
            if (view === 'results' && query) {
              handleSearch(query);
            }
          }}
        />
      )}

      {/* Stats Modal */}
      {statsModalOpen && (
        <StatsModal
          stats={stats}
          onClose={() => setStatsModalOpen(false)}
          onRefreshStats={() => {
            fetchStats();
            if (view === 'results' && query) {
              handleSearch(query);
            }
          }}
          onViewDoc={(id) => {
            setStatsModalOpen(false);
            setSelectedDocId(id);
          }}
        />
      )}
    </div>
  );
}
