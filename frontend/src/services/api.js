const API_BASE = '/api';

export async function searchDocuments(query, mode = 'tfidf', page = 1, size = 10) {
  const params = new URLSearchParams({
    q: query,
    mode,
    page: page.toString(),
    size: size.toString(),
  });

  const res = await fetch(`${API_BASE}/search?${params}`);
  if (!res.ok) {
    throw new Error(`Search request failed with HTTP ${res.status}`);
  }
  return res.json();
}

export async function getDocumentById(id) {
  const res = await fetch(`${API_BASE}/documents/${id}`);
  if (!res.ok) {
    throw new Error(`Document #${id} not found`);
  }
  return res.json();
}

export async function getIndexStats() {
  const res = await fetch(`${API_BASE}/index/stats`);
  if (!res.ok) {
    throw new Error(`Failed to fetch index stats`);
  }
  return res.json();
}

export async function checkHealth() {
  const res = await fetch(`${API_BASE}/health`);
  if (!res.ok) {
    throw new Error(`Health check failed`);
  }
  return res.json();
}

export async function ingestTextDocument(payload) {
  const res = await fetch(`${API_BASE}/ingest/text`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  });
  const data = await res.json();
  if (!res.ok) {
    throw new Error(data.error || `Ingestion failed with HTTP ${res.status}`);
  }
  return data;
}

export async function ingestUrlDocument(url) {
  const res = await fetch(`${API_BASE}/ingest/url`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ url }),
  });
  const data = await res.json();
  if (!res.ok) {
    throw new Error(data.error || `URL crawling failed with HTTP ${res.status}`);
  }
  return data;
}

export async function deleteDocument(id) {
  const res = await fetch(`${API_BASE}/documents/${id}`, {
    method: 'DELETE',
  });
  const data = await res.json();
  if (!res.ok) {
    throw new Error(data.error || `Failed to delete document #${id}`);
  }
  return data;
}

export async function getAllDocuments() {
  const res = await fetch(`${API_BASE}/documents`);
  if (!res.ok) {
    throw new Error(`Failed to fetch documents`);
  }
  return res.json();
}

export async function clearIndex() {
  const res = await fetch(`${API_BASE}/index/clear`, {
    method: 'DELETE',
  });
  const data = await res.json();
  if (!res.ok) {
    throw new Error(data.error || `Failed to clear index`);
  }
  return data;
}

export async function reloadSampleData() {
  const res = await fetch(`${API_BASE}/index/sample-data`, {
    method: 'POST',
  });
  const data = await res.json();
  if (!res.ok) {
    throw new Error(data.error || `Failed to reload sample corpus`);
  }
  return data;
}

