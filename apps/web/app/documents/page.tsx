"use client";

import { ChangeEvent, useEffect, useState } from "react";
import { Activity, RefreshCw, UploadCloud } from "lucide-react";
import { DocumentSummary, fetchDocuments, uploadDocument } from "../../lib/api";
import { getAccessToken } from "../../lib/session";
import AppShell from "../../components/AppShell";

export default function DocumentsPage() {
  const [documents, setDocuments] = useState<DocumentSummary[]>([]);
  const [token, setToken] = useState<string | null>(null);
  const [status, setStatus] = useState("Loading documents...");
  const [uploading, setUploading] = useState(false);

  useEffect(() => {
    const accessToken = getAccessToken();
    setToken(accessToken);
    if (!accessToken) {
      setStatus("Sign in to manage documents.");
      return;
    }
    loadDocuments(accessToken);
  }, []);

  async function loadDocuments(accessToken = token) {
    if (!accessToken) return;
    try {
      const nextDocuments = await fetchDocuments(accessToken);
      setDocuments(nextDocuments);
      setStatus(nextDocuments.length ? "Documents synced." : "No documents uploaded yet.");
    } catch {
      setStatus("Unable to load documents. Check the API or sign in again.");
    }
  }

  async function handleFile(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0];
    if (!file || !token) return;

    setUploading(true);
    setStatus("Uploading document...");
    try {
      await uploadDocument(token, file);
      await loadDocuments(token);
    } catch {
      setStatus("Upload failed. Use a PDF or DOCX file and try again.");
    } finally {
      setUploading(false);
      event.target.value = "";
    }
  }

  return (
    <AppShell>
      <section className="workspace">
        <header className="topbar">
          <div>
            <p className="eyebrow">Documents</p>
            <h1>Document management</h1>
          </div>
          <div className="topbar-actions">
            <button className="icon-button" onClick={() => loadDocuments()} aria-label="Refresh documents">
              <RefreshCw size={18} />
            </button>
          </div>
        </header>

        <p className="status-line">{status}</p>

        <section className="content-grid">
          <div className="panel">
            <div className="panel-header">
              <h2>Upload</h2>
              <UploadCloud size={20} />
            </div>
            <label className="upload-zone upload-input">
              <UploadCloud size={34} />
              <strong>{uploading ? "Uploading..." : "Choose PDF or DOCX"}</strong>
              <span>Files are stored locally for this MVP with checksum and tenant metadata.</span>
              <input
                type="file"
                accept=".pdf,.docx,application/pdf,application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                onChange={handleFile}
                disabled={!token || uploading}
              />
            </label>
          </div>

          <div className="panel">
            <div className="panel-header">
              <h2>Latest Files</h2>
              <span className="pill">{documents.length}</span>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Name</th>
                    <th>Status</th>
                    <th>Version</th>
                    <th>Size</th>
                    <th>Audit</th>
                  </tr>
                </thead>
                <tbody>
                  {documents.map((doc) => (
                    <tr key={doc.id}>
                      <td>{doc.fileName}</td>
                      <td>
                        <span className={`status-badge status-${doc.status.toLowerCase()}`}>
                          {doc.status}
                        </span>
                      </td>
                      <td>v{doc.version}</td>
                      <td>{formatBytes(doc.sizeBytes)}</td>
                      <td>
                        <a className="table-action" href={`/audit?documentId=${doc.id}`} title="View audit trail">
                          <Activity size={15} />
                        </a>
                      </td>
                    </tr>
                  ))}
                  {!documents.length && (
                    <tr>
                      <td colSpan={5}>No documents uploaded yet.</td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </section>
      </section>
    </AppShell>
  );
}

function formatBytes(bytes: number) {
  if (bytes < 1024) return `${bytes} B`;
  const kib = bytes / 1024;
  if (kib < 1024) return `${kib.toFixed(1)} KB`;
  return `${(kib / 1024).toFixed(1)} MB`;
}
