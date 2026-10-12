"use client";

import { useEffect, useState } from "react";
import { useParams } from "next/navigation";
import { FileCheck, ShieldAlert, ShieldCheck } from "lucide-react";

const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080/api/v1";

type VerificationData = {
  valid: boolean;
  verificationCode: string;
  fileName: string;
  signerName: string;
  signerEmail: string;
  status: string;
  signedAt: string;
  comment: string | null;
  checksumSha256: string;
};

export default function VerificationPage() {
  const params = useParams<{ code: string }>();
  const [data, setData] = useState<VerificationData | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(false);

  useEffect(() => {
    fetch(`${API_BASE_URL}/verify/${params.code}`)
      .then((res) => {
        if (!res.ok) throw new Error("not found");
        return res.json() as Promise<VerificationData>;
      })
      .then((result) => {
        setData(result);
        setLoading(false);
      })
      .catch(() => {
        setError(true);
        setLoading(false);
      });
  }, [params.code]);

  return (
    <main className="auth-page">
      <section className="form-panel verify-panel">
        <div className="form-brand">
          <FileCheck size={28} />
          <span>Sofzenix eSign Document Verification</span>
        </div>

        {loading && (
          <p className="status-line">Validating digital signature certificate...</p>
        )}

        {!loading && error && (
          <div className="verify-failure">
            <div className="verify-badge error">
              <ShieldAlert size={48} />
              <h2>Verification Failed</h2>
              <p>Could not reach the verification service. Check your network or try again.</p>
            </div>
          </div>
        )}

        {!loading && !error && data?.valid && (
          <div className="verify-success">
            <div className="verify-badge success">
              <ShieldCheck size={48} />
              <h2>Digitally Authentic Document</h2>
              <p>Verification Code: <strong>{data.verificationCode}</strong></p>
            </div>

            <div className="session-summary">
              <p><strong>Document Name</strong><span>{data.fileName}</span></p>
              <p><strong>Signer Identity</strong><span>{data.signerName} ({data.signerEmail})</span></p>
              <p><strong>Signature Status</strong><span className="status-pill completed">{data.status}</span></p>
              <p><strong>Signed At</strong><span>{data.signedAt !== "N/A" ? new Date(data.signedAt).toUTCString() : "N/A"}</span></p>
              <p><strong>SHA-256 Checksum</strong><span className="code-text">{data.checksumSha256}</span></p>
              {data.comment && (
                <p><strong>Comment</strong><span>{data.comment}</span></p>
              )}
            </div>
          </div>
        )}

        {!loading && !error && data && !data.valid && (
          <div className="verify-failure">
            <div className="verify-badge error">
              <ShieldAlert size={48} />
              <h2>Invalid or Unverified Certificate</h2>
              <p>No matching signature record for code: <strong>{params.code}</strong></p>
            </div>
          </div>
        )}
      </section>
    </main>
  );
}
