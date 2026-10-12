"use client";

import { FormEvent, useEffect, useState } from "react";
import { FileSignature, RefreshCw, Send } from "lucide-react";
import {
  createSignatureRequest,
  DocumentSummary,
  fetchDocuments,
  fetchSignatureRequests,
  SignatureRequestSummary,
  SigningMode
} from "../../lib/api";
import { getAccessToken } from "../../lib/session";
import AppShell from "../../components/AppShell";

const signingModes: SigningMode[] = ["SINGLE_SIGNER", "SEQUENTIAL", "PARALLEL"];

export default function SignaturesPage() {
  const [token, setToken] = useState<string | null>(null);
  const [documents, setDocuments] = useState<DocumentSummary[]>([]);
  const [requests, setRequests] = useState<SignatureRequestSummary[]>([]);
  const [documentId, setDocumentId] = useState("");
  const [signingMode, setSigningMode] = useState<SigningMode>("SINGLE_SIGNER");
  const [firstName, setFirstName] = useState("");
  const [firstEmail, setFirstEmail] = useState("");
  const [secondName, setSecondName] = useState("");
  const [secondEmail, setSecondEmail] = useState("");
  const [status, setStatus] = useState("Loading signature requests...");
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    const accessToken = getAccessToken();
    setToken(accessToken);
    if (!accessToken) {
      setStatus("Sign in to create signature requests.");
      return;
    }
    loadData(accessToken);
  }, []);

  async function loadData(accessToken = token) {
    if (!accessToken) {
      return;
    }
    try {
      const [nextDocuments, nextRequests] = await Promise.all([
        fetchDocuments(accessToken),
        fetchSignatureRequests(accessToken)
      ]);
      setDocuments(nextDocuments);
      setRequests(nextRequests);
      setDocumentId((current) => current || nextDocuments[0]?.id || "");
      setStatus("Signature workspace synced.");
    } catch {
      setStatus("Unable to load signature data. Check the API or sign in again.");
    }
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!token) {
      setStatus("Sign in before creating a request.");
      return;
    }

    const recipients = [
      { name: firstName, email: firstEmail, signingOrder: 1 },
      ...(signingMode === "SINGLE_SIGNER" || !secondName || !secondEmail ? [] : [{ name: secondName, email: secondEmail, signingOrder: 2 }])
    ];

    setSubmitting(true);
    setStatus("Creating signature request...");
    try {
      await createSignatureRequest(token, { documentId, signingMode, recipients });
      setFirstName("");
      setFirstEmail("");
      setSecondName("");
      setSecondEmail("");
      await loadData(token);
    } catch {
      setStatus("Request creation failed. Check the document and recipient fields.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <AppShell>
      <section className="workspace">
        <header className="topbar">
          <div>
            <p className="eyebrow">Signatures</p>
            <h1>Signature requests</h1>
          </div>
          <div className="topbar-actions">
            <button className="icon-button" onClick={() => loadData()} aria-label="Refresh signature requests">
              <RefreshCw size={18} />
            </button>
          </div>
        </header>

        <p className="status-line">{status}</p>

        <section className="content-grid">
          <form className="panel form-grid" onSubmit={submit}>
            <div className="panel-header">
              <h2>New Request</h2>
              <FileSignature size={20} />
            </div>
            <label>
              Document
              <select value={documentId} onChange={(event) => setDocumentId(event.target.value)} required>
                <option value="">Select a document</option>
                {documents.map((document) => (
                  <option key={document.id} value={document.id}>{document.fileName}</option>
                ))}
              </select>
            </label>
            <label>
              Signing mode
              <select value={signingMode} onChange={(event) => setSigningMode(event.target.value as SigningMode)}>
                {signingModes.map((mode) => <option key={mode} value={mode}>{mode}</option>)}
              </select>
            </label>
            <label>
              Recipient name
              <input value={firstName} onChange={(event) => setFirstName(event.target.value)} required />
            </label>
            <label>
              Recipient email
              <input value={firstEmail} onChange={(event) => setFirstEmail(event.target.value)} type="email" required />
            </label>
            {signingMode !== "SINGLE_SIGNER" ? (
              <>
                <label>
                  Second recipient
                  <input value={secondName} onChange={(event) => setSecondName(event.target.value)} />
                </label>
                <label>
                  Second email
                  <input value={secondEmail} onChange={(event) => setSecondEmail(event.target.value)} type="email" />
                </label>
              </>
            ) : null}
            <button type="submit" disabled={!token || submitting || !documents.length}>
              <Send size={16} />
              {submitting ? "Creating..." : "Create request"}
            </button>
          </form>

          <div className="panel">
            <div className="panel-header">
              <h2>Requests</h2>
              <span className="pill">{requests.length}</span>
            </div>
            <div className="stack-list">
              {requests.map((request) => (
                <article className="list-card" key={request.id}>
                  <div>
                    <strong>{request.signingMode}</strong>
                    <span>{request.status} · {request.recipients.length} recipient(s)</span>
                  </div>
                  {request.recipients.map((recipient) => (
                    <p key={recipient.id}>
                      {recipient.name} · {recipient.status}
                      {recipient.signingToken ? <a href={`/sign/${recipient.signingToken}`}> Open signer link</a> : null}
                    </p>
                  ))}
                </article>
              ))}
              {!requests.length ? <p>No signature requests yet.</p> : null}
            </div>
          </div>
        </section>
      </section>
    </AppShell>
  );
}
