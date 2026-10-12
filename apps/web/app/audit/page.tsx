"use client";

import { Suspense, useEffect, useState } from "react";
import { useSearchParams } from "next/navigation";
import { Activity, RefreshCw, ShieldCheck } from "lucide-react";
import {
  AuditEventSummary,
  DocumentSummary,
  fetchDocumentAuditTrail,
  fetchDocuments
} from "../../lib/api";
import { getAccessToken } from "../../lib/session";
import AppShell from "../../components/AppShell";

function AuditContent() {
  const searchParams = useSearchParams();
  const initialDocId = searchParams.get("documentId") ?? "";

  const [token, setToken] = useState<string | null>(null);
  const [documents, setDocuments] = useState<DocumentSummary[]>([]);
  const [selectedDocId, setSelectedDocId] = useState(initialDocId);
  const [events, setEvents] = useState<AuditEventSummary[]>([]);
  const [status, setStatus] = useState("Select a document to view its audit trail.");
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    const accessToken = getAccessToken();
    setToken(accessToken);
    if (!accessToken) {
      setStatus("Sign in to view audit trails.");
      return;
    }
    fetchDocuments(accessToken)
      .then((docs) => {
        setDocuments(docs);
        const targetId = initialDocId || docs[0]?.id || "";
        setSelectedDocId(targetId);
        if (targetId) loadAudit(accessToken, targetId);
      })
      .catch(() => setStatus("Unable to load documents."));
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  async function loadAudit(accessToken: string | null = token, docId: string = selectedDocId) {
    if (!accessToken || !docId) return;
    setLoading(true);
    setStatus("Loading audit trail...");
    try {
      const trail = await fetchDocumentAuditTrail(accessToken, docId);
      setEvents(trail);
      setStatus(trail.length ? `${trail.length} event(s) found.` : "No audit events for this document yet.");
    } catch {
      setStatus("Unable to load audit trail.");
    } finally {
      setLoading(false);
    }
  }

  function handleDocChange(docId: string) {
    setSelectedDocId(docId);
    loadAudit(token, docId);
  }

  const selectedDoc = documents.find((d) => d.id === selectedDocId);

  return (
    <AppShell>
      <section className="workspace">
        <header className="topbar">
          <div>
            <p className="eyebrow">Audit Trail</p>
            <h1>Document audit history</h1>
          </div>
          <div className="topbar-actions">
            <button
              className="icon-button"
              onClick={() => loadAudit()}
              disabled={loading}
              aria-label="Refresh audit trail"
            >
              <RefreshCw size={18} />
            </button>
          </div>
        </header>

        <p className="status-line">{status}</p>

        <section className="content-grid">
          <div className="panel form-grid" style={{ alignContent: "start" }}>
            <div className="panel-header">
              <h2>Select Document</h2>
              <Activity size={20} />
            </div>
            <label>
              Document
              <select
                value={selectedDocId}
                onChange={(e) => handleDocChange(e.target.value)}
              >
                <option value="">— choose a document —</option>
                {documents.map((doc) => (
                  <option key={doc.id} value={doc.id}>{doc.fileName}</option>
                ))}
              </select>
            </label>
            {selectedDoc && (
              <div className="audit-doc-meta">
                <p><strong>Status</strong><span>{selectedDoc.status}</span></p>
                <p><strong>Version</strong><span>v{selectedDoc.version}</span></p>
                <p><strong>Size</strong><span>{formatBytes(selectedDoc.sizeBytes)}</span></p>
                <p><strong>Uploaded</strong><span>{new Date(selectedDoc.uploadedAt).toLocaleString()}</span></p>
              </div>
            )}
          </div>

          <div className="panel">
            <div className="panel-header">
              <h2>Events</h2>
              <span className="pill">{events.length}</span>
            </div>
            <div className="stack-list">
              {events.map((event, idx) => (
                <article className="audit-event" key={event.id}>
                  <div className="audit-event-header">
                    <span className="audit-index">{idx + 1}</span>
                    <strong>{formatEventType(event.eventType)}</strong>
                    <time className="audit-time">{new Date(event.createdAt).toLocaleString()}</time>
                  </div>
                  <div className="audit-hash-row">
                    <ShieldCheck size={13} />
                    <span title={event.eventHash} className="hash-value">{event.eventHash.slice(0, 16)}…</span>
                    {event.previousEventHash && (
                      <span className="hash-prev" title={event.previousEventHash}>
                        ← {event.previousEventHash.slice(0, 16)}…
                      </span>
                    )}
                  </div>
                </article>
              ))}
              {!events.length && <p>No events to display.</p>}
            </div>
          </div>
        </section>
      </section>
    </AppShell>
  );
}

function formatEventType(raw: string) {
  return raw.replace(/_/g, " ").toLowerCase().replace(/^\w/, (c) => c.toUpperCase());
}

function formatBytes(bytes: number) {
  if (bytes < 1024) return `${bytes} B`;
  const kib = bytes / 1024;
  if (kib < 1024) return `${kib.toFixed(1)} KB`;
  return `${(kib / 1024).toFixed(1)} MB`;
}

export default function AuditPage() {
  return (
    <Suspense fallback={<AppShell><section className="workspace"><p className="status-line">Loading...</p></section></AppShell>}>
      <AuditContent />
    </Suspense>
  );
}
