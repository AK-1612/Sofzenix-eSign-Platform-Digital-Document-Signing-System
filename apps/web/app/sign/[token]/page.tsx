"use client";

import { useEffect, useState } from "react";
import { useParams } from "next/navigation";
import { FileSignature, PenTool, ShieldCheck, XCircle } from "lucide-react";
import {
  approveSigningSession,
  completeSigningSession,
  fetchSigningSession,
  rejectSigningSession,
  SigningSessionSummary
} from "../../../lib/api";
import DocumentViewer from "../../../components/DocumentViewer";
import SignatureCanvasModal, { SignatureOutput } from "../../../components/SignatureCanvasModal";

const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080/api/v1";

export default function SignPage() {
  const params = useParams<{ token: string }>();
  const [session, setSession] = useState<SigningSessionSummary | null>(null);
  const [status, setStatus] = useState("Opening secure eSign session...");
  const [busy, setBusy] = useState(false);
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [signatureOutput, setSignatureOutput] = useState<SignatureOutput | null>(null);
  const [rejectComment, setRejectComment] = useState("");
  const [showRejectBox, setShowRejectBox] = useState(false);
  const [pdfUrl, setPdfUrl] = useState<string | undefined>(undefined);

  useEffect(() => {
    fetchSigningSession(params.token)
      .then((value) => {
        setSession(value);
        setStatus("Signing session active. Review document and place your signature.");
        setPdfUrl(`${API_BASE_URL}/signing-sessions/${params.token}/content`);
      })
      .catch(() => setStatus("This signing link is invalid, expired, or already used."));
  }, [params.token]);

  async function handleComplete(sigOutput?: SignatureOutput) {
    setBusy(true);
    setStatus("Stamping digital signature certificate and updating document...");
    try {
      const activeSig = sigOutput ?? signatureOutput;
      const value = await completeSigningSession(params.token, {
        signatureType: activeSig?.signatureType ?? "DRAWN",
        signatureData: activeSig?.signatureData ?? "",
        initials: activeSig?.initials ?? ""
      });
      setSession(value);
      setStatus("Document successfully signed and verified!");
    } catch {
      setStatus("Unable to complete signing session.");
    } finally {
      setBusy(false);
      setIsModalOpen(false);
    }
  }

  async function handleApprove() {
    setBusy(true);
    setStatus("Approving document...");
    try {
      const value = await approveSigningSession(params.token, "Approved");
      setSession(value);
      setStatus("Document approved!");
    } catch {
      setStatus("Unable to approve signing session.");
    } finally {
      setBusy(false);
    }
  }

  async function handleReject() {
    setBusy(true);
    setStatus("Rejecting document request...");
    try {
      const value = await rejectSigningSession(params.token, rejectComment);
      setSession(value);
      setStatus("Document request rejected.");
    } catch {
      setStatus("Unable to reject signing session.");
    } finally {
      setBusy(false);
      setShowRejectBox(false);
    }
  }

  function handleSignatureConfirm(output: SignatureOutput) {
    setSignatureOutput(output);
    setIsModalOpen(false);
    handleComplete(output);
  }

  const isSigned = session?.recipientStatus === "SIGNED";
  const isRejected = session?.recipientStatus === "REJECTED";

  return (
    <main className="esign-workspace">
      <header className="workspace-header">
        <div className="form-brand">
          <FileSignature size={26} />
          <div>
            <strong>Sofzenix eSign Studio</strong>
            <span className="subtitle">Legally Compliant Digital Signature Portal</span>
          </div>
        </div>
        {session && (
          <div className="signer-badge">
            <ShieldCheck size={16} />
            <span>
              Signing as: <strong>{session.recipientName}</strong> ({session.recipientEmail})
            </span>
          </div>
        )}
      </header>

      <div className="workspace-body">
        <div className="viewer-pane">
          <DocumentViewer
            documentId={session?.documentId ?? "doc-1"}
            documentName={`Document #${session?.documentId?.substring(0, 8) ?? "Draft"}`}
            pdfUrl={!isSigned ? pdfUrl : undefined}
            signaturePlaced={Boolean(signatureOutput || isSigned)}
            signaturePreviewText={
              signatureOutput?.signatureType === "AADHAAR_ESIGN"
                ? "Aadhaar eSign Verified ✓"
                : signatureOutput?.initials
                ? `Signed (${signatureOutput.initials})`
                : isSigned
                ? "Signed ✓"
                : "Signature Box"
            }
            onPlaceSignature={() => setIsModalOpen(true)}
          />
        </div>

        <aside className="control-pane">
          <h3>Signing Details</h3>
          <p className="status-line">{status}</p>

          {session && (
            <div className="session-summary">
              <p>
                <strong>Recipient Status</strong>
                <span className={`status-pill ${session.recipientStatus.toLowerCase()}`}>
                  {session.recipientStatus}
                </span>
              </p>
              <p>
                <strong>Workflow Status</strong>
                <span className="status-pill">{session.requestStatus}</span>
              </p>
              <p>
                <strong>Expires At</strong>
                <span>
                  {session.expiresAt ? new Date(session.expiresAt).toLocaleDateString() : "Never"}
                </span>
              </p>
            </div>
          )}

          <div className="action-stack">
            <button
              type="button"
              className="primary-button full-width"
              onClick={() => setIsModalOpen(true)}
              disabled={!session || busy || isSigned || isRejected}
            >
              <PenTool size={18} />
              {isSigned ? "Signed & Locked" : "Create & Place Signature"}
            </button>

            <button
              type="button"
              className="secondary-button full-width"
              onClick={handleApprove}
              disabled={!session || busy || isSigned || isRejected}
            >
              <ShieldCheck size={18} />
              Approve Document
            </button>

            {showRejectBox ? (
              <div className="reject-box">
                <textarea
                  className="text-input"
                  placeholder="Provide reason for rejecting..."
                  rows={3}
                  value={rejectComment}
                  onChange={(e) => setRejectComment(e.target.value)}
                />
                <div className="button-row margin-top">
                  <button
                    type="button"
                    className="danger-button small"
                    onClick={handleReject}
                    disabled={busy}
                  >
                    Confirm Reject
                  </button>
                  <button
                    type="button"
                    className="secondary-button small"
                    onClick={() => setShowRejectBox(false)}
                  >
                    Cancel
                  </button>
                </div>
              </div>
            ) : (
              <button
                type="button"
                className="secondary-button full-width"
                onClick={() => setShowRejectBox(true)}
                disabled={!session || busy || isSigned || isRejected}
              >
                <XCircle size={18} />
                Reject Request
              </button>
            )}
          </div>
        </aside>
      </div>

      <SignatureCanvasModal
        signerName={session?.recipientName ?? "Guest Signer"}
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        onConfirm={handleSignatureConfirm}
      />
    </main>
  );
}
