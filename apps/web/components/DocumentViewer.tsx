"use client";

import { useState } from "react";
import { ChevronLeft, ChevronRight, FileText, ZoomIn, ZoomOut } from "lucide-react";

interface Props {
  documentId: string;
  documentName?: string;
  pdfUrl?: string;
  signaturePlaced?: boolean;
  signaturePreviewText?: string;
  onPlaceSignature?: () => void;
}

export default function DocumentViewer({
  documentName = "Document Preview",
  pdfUrl,
  signaturePlaced = false,
  signaturePreviewText = "Signature Field",
  onPlaceSignature
}: Props) {
  const [page, setPage] = useState(1);
  const [zoom, setZoom] = useState(100);

  return (
    <div className="document-viewer-card">
      <div className="viewer-toolbar">
        <div className="document-info">
          <FileText size={18} />
          <span className="doc-title">{documentName}</span>
        </div>
        <div className="toolbar-controls">
          <button
            type="button"
            className="icon-btn"
            disabled={page <= 1}
            onClick={() => setPage((p) => Math.max(1, p - 1))}
          >
            <ChevronLeft size={16} />
          </button>
          <span className="page-indicator">Page {page} of 1</span>
          <button type="button" className="icon-btn" onClick={() => setPage((p) => p + 1)}>
            <ChevronRight size={16} />
          </button>
          <span className="divider" />
          <button type="button" className="icon-btn" onClick={() => setZoom((z) => Math.max(50, z - 10))}>
            <ZoomOut size={16} />
          </button>
          <span className="page-indicator">{zoom}%</span>
          <button type="button" className="icon-btn" onClick={() => setZoom((z) => Math.min(200, z + 10))}>
            <ZoomIn size={16} />
          </button>
        </div>
      </div>

      <div className="viewer-viewport" style={{ zoom: `${zoom}%` }}>
        {pdfUrl ? (
          <iframe src={pdfUrl} className="pdf-iframe" title={documentName} />
        ) : (
          <div className="doc-page-mock">
            <div className="mock-header">
              <h2>SOFZENIX eSIGN CONTRACT AGREEMENT</h2>
              <p className="doc-meta">Document ID: {documentName} | Version 1.0</p>
            </div>
            <div className="mock-body">
              <p>
                THIS ELECTRONIC SIGNATURE AGREEMENT is entered into by and between the Signing Recipient and the Organization.
                By executing this document via the Sofzenix eSign Platform, the parties agree that electronic signatures,
                drawn, typed, or verified via Aadhaar PKI certificates, hold legally binding effect under applicable electronic transaction laws.
              </p>
              <br />
              <p>
                1. <strong>AUTHENTICATION & AUDIT TRAIL:</strong> All signature actions are cryptographically hashed and linked to recipient IP address,
                device user agent, and timestamp.
              </p>
              <p>
                2. <strong>TAMPER-EVIDENT INTEGRITY:</strong> The completed document is locked with an embedded verification QR code.
              </p>
            </div>

            {/* Interactive Signature Placement Box */}
            <div className="signature-placement-zone">
              <p className="zone-label">REQUIRED SIGNATURE FIELD</p>
              {signaturePlaced ? (
                <div className="placed-signature-badge">
                  <span className="sig-text">{signaturePreviewText}</span>
                  <span className="sig-verified">✓ Signed & Validated</span>
                </div>
              ) : (
                <button type="button" className="place-sig-btn" onClick={onPlaceSignature}>
                  ✍️ Click to Place eSignature Here
                </button>
              )}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
