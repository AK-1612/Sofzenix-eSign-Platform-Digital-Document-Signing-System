"use client";

import { ChangeEvent, DragEvent, FormEvent, Suspense, useEffect, useState } from "react";
import { useSearchParams } from "next/navigation";
import { Activity, Archive, Download, Eye, History, RefreshCw, Search, Trash2, UploadCloud } from "lucide-react";
import {
  archiveDocument,
  deleteDocument,
  DocumentSummary,
  DocumentVersionSummary,
  downloadDocumentContent,
  fetchDocuments,
  fetchDocumentVersions,
  uploadDocument,
  uploadDocumentVersion
} from "../../lib/api";
import { getAccessToken } from "../../lib/session";
import AppShell from "../../components/AppShell";
import DocumentViewer from "../../components/DocumentViewer";

function DocumentsContent() {
  const searchParams = useSearchParams();
  const [documents, setDocuments] = useState<DocumentSummary[]>([]);
  const [token, setToken] = useState<string | null>(null);
  const [status, setStatus] = useState("Loading documents...");
  const [uploading, setUploading] = useState(false);
  const [dragActive, setDragActive] = useState(false);
  const [searchQuery, setSearchQuery] = useState(searchParams.get("q") ?? "");
  const [previewDoc, setPreviewDoc] = useState<DocumentSummary | null>(null);
  const [previewUrl, setPreviewUrl] = useState<string | undefined>(undefined);
  const [versionsDoc, setVersionsDoc] = useState<DocumentSummary | null>(null);
  const [versions, setVersions] = useState<DocumentVersionSummary[]>([]);

  useEffect(() => {
    const accessToken = getAccessToken();
    setToken(accessToken);
    if (!accessToken) {
      setStatus("Sign in to manage documents.");
      return;
    }
    loadDocuments(accessToken, searchParams.get("q") ?? "");
  }, [searchParams]);

  async function loadDocuments(accessToken = token, query = searchQuery) {
    if (!accessToken) return;
    try {
      const nextDocuments = await fetchDocuments(accessToken, query);
      setDocuments(nextDocuments);
      setStatus(nextDocuments.length ? "Documents synced." : "No matching documents found.");
    } catch {
      setStatus("Unable to load documents. Check the API or sign in again.");
    }
  }

  async function uploadFiles(files: FileList | null) {
    if (!files || !files.length || !token) return;
    setUploading(true);
    setStatus(`Uploading ${files.length} document(s)...`);
    try {
      for (const file of Array.from(files)) {
        await uploadDocument(token, file);
      }
      await loadDocuments(token, searchQuery);
    } catch {
      setStatus("Upload failed. Use PDF or DOCX files and try again.");
    } finally {
      setUploading(false);
    }
  }

  function handleFile(event: ChangeEvent<HTMLInputElement>) {
    uploadFiles(event.target.files);
    event.target.value = "";
  }

  function handleDrop(event: DragEvent<HTMLLabelElement>) {
    event.preventDefault();
    setDragActive(false);
    uploadFiles(event.dataTransfer.files);
  }

  function handleSearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    loadDocuments(token, searchQuery);
  }

  async function handlePreview(doc: DocumentSummary) {
    if (!token) return;
    try {
      const blob = await downloadDocumentContent(token, doc.id);
      if (previewUrl) window.URL.revokeObjectURL(previewUrl);
      const url = window.URL.createObjectURL(blob);
      setPreviewUrl(url);
      setPreviewDoc(doc);
    } catch {
      setStatus(`Failed to preview ${doc.fileName}.`);
    }
  }

  async function handleViewVersions(doc: DocumentSummary) {
    if (!token) return;
    try {
      const list = await fetchDocumentVersions(token, doc.id);
      setVersionsDoc(doc);
      setVersions(list);
    } catch {
      setStatus(`Failed to load versions for ${doc.fileName}.`);
    }
  }

  async function handleUploadVersion(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0];
    if (!file || !token || !versionsDoc) return;
    setUploading(true);
    try {
      const updated = await uploadDocumentVersion(token, versionsDoc.id, file);
      setVersionsDoc(updated);
      const list = await fetchDocumentVersions(token, updated.id);
      setVersions(list);
      await loadDocuments(token, searchQuery);
      setStatus(`Uploaded v${updated.version} for ${updated.fileName}.`);
    } catch {
      setStatus("Version upload failed.");
    } finally {
      setUploading(false);
      event.target.value = "";
    }
  }

  async function handleDownload(doc: DocumentSummary) {
    if (!token) return;
    try {
      const blob = await downloadDocumentContent(token, doc.id);
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = doc.fileName;
      a.click();
      window.URL.revokeObjectURL(url);
    } catch {
      setStatus(`Failed to download ${doc.fileName}.`);
    }
  }

  async function handleArchive(doc: DocumentSummary) {
    if (!token) return;
    try {
      await archiveDocument(token, doc.id);
      await loadDocuments(token, searchQuery);
      setStatus(`Archived ${doc.fileName}.`);
    } catch {
      setStatus(`Failed to archive ${doc.fileName}.`);
    }
  }

  async function handleDelete(doc: DocumentSummary) {
    if (!token) return;
    try {
      await deleteDocument(token, doc.id);
      await loadDocuments(token, searchQuery);
      setStatus(`Deleted ${doc.fileName}.`);
    } catch {
      setStatus(`Failed to delete ${doc.fileName}.`);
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
            <form onSubmit={handleSearch} className="search">
              <Search size={16} />
              <input
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search documents by name"
              />
            </form>
            <button className="icon-button" onClick={() => loadDocuments(token, searchQuery)} aria-label="Refresh documents">
              <RefreshCw size={18} />
            </button>
          </div>
        </header>

        <p className="status-line">{status}</p>

        <section className="content-grid">
          <div className="panel">
            <div className="panel-header">
              <h2>Upload (AES-256 Encrypted)</h2>
              <UploadCloud size={20} />
            </div>
            <label
              className={`upload-zone upload-input ${dragActive ? "active" : ""}`}
              onDragOver={(e) => {
                e.preventDefault();
                setDragActive(true);
              }}
              onDragLeave={() => setDragActive(false)}
              onDrop={handleDrop}
            >
              <UploadCloud size={34} />
              <strong>{uploading ? "Uploading..." : "Drag & drop or choose PDF / DOCX"}</strong>
              <span>Multiple files supported. Virus-scanned and encrypted at rest with AES-256.</span>
              <input
                type="file"
                multiple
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
                    <th>Actions</th>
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
                      <td style={{ display: "flex", gap: 6 }}>
                        <button type="button" className="table-action" title="Preview" onClick={() => handlePreview(doc)}>
                          <Eye size={15} />
                        </button>
                        <button type="button" className="table-action" title="Versions" onClick={() => handleViewVersions(doc)}>
                          <History size={15} />
                        </button>
                        <button type="button" className="table-action" title="Download" onClick={() => handleDownload(doc)}>
                          <Download size={15} />
                        </button>
                        <a className="table-action" href={`/audit?documentId=${doc.id}`} title="View audit trail">
                          <Activity size={15} />
                        </a>
                        {doc.status !== "ARCHIVED" && doc.status !== "DELETED" && (
                          <button type="button" className="table-action" title="Archive" onClick={() => handleArchive(doc)}>
                            <Archive size={15} />
                          </button>
                        )}
                        {doc.status !== "DELETED" && (
                          <button type="button" className="table-action" title="Delete" onClick={() => handleDelete(doc)}>
                            <Trash2 size={15} />
                          </button>
                        )}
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

        {previewDoc && (
          <section className="panel" style={{ marginTop: "1rem" }}>
            <div className="panel-header">
              <h2>Preview: {previewDoc.fileName} (v{previewDoc.version})</h2>
              <button type="button" className="text-button" onClick={() => setPreviewDoc(null)}>Close</button>
            </div>
            <DocumentViewer
              documentId={previewDoc.id}
              documentName={previewDoc.fileName}
              pdfUrl={previewDoc.contentType === "application/pdf" ? previewUrl : undefined}
              signaturePlaced={previewDoc.status === "COMPLETED"}
              signaturePreviewText={previewDoc.status === "COMPLETED" ? "Signed ✓" : undefined}
            />
          </section>
        )}

        {versionsDoc && (
          <section className="panel" style={{ marginTop: "1rem" }}>
            <div className="panel-header">
              <h2>Version History: {versionsDoc.fileName}</h2>
              <div style={{ display: "flex", gap: "0.75rem", alignItems: "center" }}>
                <label className="text-button" style={{ cursor: "pointer" }}>
                  Upload New Version
                  <input
                    type="file"
                    style={{ display: "none" }}
                    accept=".pdf,.docx,application/pdf,application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                    onChange={handleUploadVersion}
                    disabled={uploading}
                  />
                </label>
                <button type="button" className="text-button" onClick={() => setVersionsDoc(null)}>Close</button>
              </div>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Version</th>
                    <th>Uploaded By</th>
                    <th>SHA-256</th>
                    <th>Size</th>
                    <th>Created</th>
                  </tr>
                </thead>
                <tbody>
                  {versions.map((v) => (
                    <tr key={v.id}>
                      <td>v{v.versionNumber}</td>
                      <td>{v.uploadedByName}</td>
                      <td className="code-text">{v.checksumSha256.slice(0, 16)}…</td>
                      <td>{formatBytes(v.sizeBytes)}</td>
                      <td>{new Date(v.createdAt).toLocaleString()}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        )}
      </section>
    </AppShell>
  );
}

export default function DocumentsPage() {
  return (
    <Suspense fallback={<AppShell><section className="workspace"><p className="status-line">Loading documents...</p></section></AppShell>}>
      <DocumentsContent />
    </Suspense>
  );
}

function formatBytes(bytes: number) {
  if (bytes < 1024) return `${bytes} B`;
  const kib = bytes / 1024;
  if (kib < 1024) return `${kib.toFixed(1)} KB`;
  return `${(kib / 1024).toFixed(1)} MB`;
}
