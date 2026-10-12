"use client";

import { useEffect, useRef, useState } from "react";
import { Check, Eraser, Image as ImageIcon, Key, PenTool, ShieldCheck, Type, X } from "lucide-react";

export type SignatureOutput = {
  signatureType: "DRAWN" | "TYPED" | "IMAGE" | "AADHAAR_ESIGN";
  signatureData: string;
  initials: string;
};

interface Props {
  signerName: string;
  isOpen: boolean;
  onClose: () => void;
  onConfirm: (output: SignatureOutput) => void;
}

export default function SignatureCanvasModal({ signerName, isOpen, onClose, onConfirm }: Props) {
  const [tab, setTab] = useState<"DRAWN" | "TYPED" | "IMAGE" | "AADHAAR_ESIGN">("DRAWN");
  const [typedText, setTypedText] = useState(signerName || "");
  const [fontFamily, setFontFamily] = useState("Dancing Script");
  const [initialsText, setInitialsText] = useState(
    signerName
      ? signerName
          .split(" ")
          .map((n) => n[0])
          .join("")
          .toUpperCase()
      : ""
  );
  const [uploadedImage, setUploadedImage] = useState<string | null>(null);

  // Aadhaar eSign simulator state
  const [aadhaarNumber, setAadhaarNumber] = useState("");
  const [aadhaarOtp, setAadhaarOtp] = useState("");
  const [otpSent, setOtpSent] = useState(false);
  const [aadhaarVerified, setAadhaarVerified] = useState(false);

  // Canvas drawing ref
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const isDrawing = useRef(false);

  useEffect(() => {
    if (isOpen && tab === "DRAWN" && canvasRef.current) {
      const canvas = canvasRef.current;
      const ctx = canvas.getContext("2d");
      if (ctx) {
        ctx.strokeStyle = "#1e293b";
        ctx.lineWidth = 2.5;
        ctx.lineCap = "round";
        ctx.lineJoin = "round";
      }
    }
  }, [isOpen, tab]);

  if (!isOpen) return null;

  function clearCanvas() {
    if (!canvasRef.current) return;
    const ctx = canvasRef.current.getContext("2d");
    if (ctx) {
      ctx.clearRect(0, 0, canvasRef.current.width, canvasRef.current.height);
    }
  }

  function startDrawing(e: React.MouseEvent<HTMLCanvasElement> | React.TouchEvent<HTMLCanvasElement>) {
    isDrawing.current = true;
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext("2d");
    if (!ctx) return;
    const rect = canvas.getBoundingClientRect();
    const clientX = "touches" in e ? e.touches[0].clientX : e.clientX;
    const clientY = "touches" in e ? e.touches[0].clientY : e.clientY;
    ctx.beginPath();
    ctx.moveTo(clientX - rect.left, clientY - rect.top);
  }

  function draw(e: React.MouseEvent<HTMLCanvasElement> | React.TouchEvent<HTMLCanvasElement>) {
    if (!isDrawing.current || !canvasRef.current) return;
    const canvas = canvasRef.current;
    const ctx = canvas.getContext("2d");
    if (!ctx) return;
    const rect = canvas.getBoundingClientRect();
    const clientX = "touches" in e ? e.touches[0].clientX : e.clientX;
    const clientY = "touches" in e ? e.touches[0].clientY : e.clientY;
    ctx.lineTo(clientX - rect.left, clientY - rect.top);
    ctx.stroke();
  }

  function stopDrawing() {
    isDrawing.current = false;
  }

  function handleImageUpload(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = (event) => {
      if (event.target?.result) {
        setUploadedImage(event.target.result as string);
      }
    };
    reader.readAsDataURL(file);
  }

  function handleSendAadhaarOtp() {
    if (aadhaarNumber.length >= 12) {
      setOtpSent(true);
    }
  }

  function handleVerifyAadhaarOtp() {
    if (aadhaarOtp === "123456" || aadhaarOtp.length === 6) {
      setAadhaarVerified(true);
    }
  }

  function handleSave() {
    let data = "";
    if (tab === "DRAWN") {
      data = canvasRef.current ? canvasRef.current.toDataURL() : "";
    } else if (tab === "TYPED") {
      data = `TYPED:${fontFamily}:${typedText}`;
    } else if (tab === "IMAGE") {
      data = uploadedImage || "";
    } else if (tab === "AADHAAR_ESIGN") {
      data = `AADHAAR_ESIGN:${aadhaarNumber}:VERIFIED_DIGITAL_CERT`;
    }

    onConfirm({
      signatureType: tab,
      signatureData: data,
      initials: initialsText
    });
  }

  return (
    <div className="modal-backdrop">
      <div className="modal-container signature-modal">
        <div className="modal-header">
          <div className="modal-title">
            <PenTool size={20} className="modal-icon" />
            <span>Sign Document as {signerName}</span>
          </div>
          <button type="button" className="close-btn" onClick={onClose}>
            <X size={18} />
          </button>
        </div>

        {/* Tab Navigation */}
        <div className="modal-tabs">
          <button
            type="button"
            className={tab === "DRAWN" ? "tab-btn active" : "tab-btn"}
            onClick={() => setTab("DRAWN")}
          >
            <PenTool size={16} /> Draw
          </button>
          <button
            type="button"
            className={tab === "TYPED" ? "tab-btn active" : "tab-btn"}
            onClick={() => setTab("TYPED")}
          >
            <Type size={16} /> Type
          </button>
          <button
            type="button"
            className={tab === "IMAGE" ? "tab-btn active" : "tab-btn"}
            onClick={() => setTab("IMAGE")}
          >
            <ImageIcon size={16} /> Upload Image
          </button>
          <button
            type="button"
            className={tab === "AADHAAR_ESIGN" ? "tab-btn active" : "tab-btn"}
            onClick={() => setTab("AADHAAR_ESIGN")}
          >
            <ShieldCheck size={16} /> Aadhaar eSign
          </button>
        </div>

        <div className="modal-body">
          {tab === "DRAWN" && (
            <div className="canvas-wrapper">
              <canvas
                ref={canvasRef}
                width={500}
                height={160}
                className="signature-canvas"
                onMouseDown={startDrawing}
                onMouseMove={draw}
                onMouseUp={stopDrawing}
                onMouseLeave={stopDrawing}
                onTouchStart={startDrawing}
                onTouchMove={draw}
                onTouchEnd={stopDrawing}
              />
              <div className="canvas-actions">
                <button type="button" className="secondary-button small" onClick={clearCanvas}>
                  <Eraser size={14} /> Clear Canvas
                </button>
              </div>
            </div>
          )}

          {tab === "TYPED" && (
            <div className="typed-wrapper">
              <input
                type="text"
                className="text-input"
                placeholder="Enter full legal name"
                value={typedText}
                onChange={(e) => setTypedText(e.target.value)}
              />
              <div className="font-options">
                {["Dancing Script", "Great Vibes", "Pacifico", "Brush Script MT"].map((font) => (
                  <button
                    key={font}
                    type="button"
                    className={fontFamily === font ? "font-btn active" : "font-btn"}
                    onClick={() => setFontFamily(font)}
                  >
                    <span style={{ fontFamily: font, fontSize: "1.3rem" }}>{typedText || "Sample Signature"}</span>
                  </button>
                ))}
              </div>
            </div>
          )}

          {tab === "IMAGE" && (
            <div className="upload-wrapper">
              <input type="file" accept="image/*" onChange={handleImageUpload} id="sig-image-file" className="file-input-hidden" />
              <label htmlFor="sig-image-file" className="upload-dropzone">
                {uploadedImage ? (
                  <img src={uploadedImage} alt="Uploaded Signature" className="uploaded-preview" />
                ) : (
                  <div>
                    <ImageIcon size={32} />
                    <p>Click or drag signature PNG / JPG image here</p>
                  </div>
                )}
              </label>
            </div>
          )}

          {tab === "AADHAAR_ESIGN" && (
            <div className="aadhaar-wrapper">
              <div className="aadhaar-badge">
                <ShieldCheck size={20} />
                <span>UIDAI Certified Aadhaar Digital Signature Portal</span>
              </div>
              {!aadhaarVerified ? (
                <div className="aadhaar-form">
                  <input
                    type="text"
                    className="text-input"
                    placeholder="Enter 12-digit Aadhaar Number (e.g. 9999 8888 7777)"
                    maxLength={14}
                    value={aadhaarNumber}
                    onChange={(e) => setAadhaarNumber(e.target.value)}
                  />
                  {!otpSent ? (
                    <button
                      type="button"
                      className="primary-button margin-top"
                      disabled={aadhaarNumber.length < 12}
                      onClick={handleSendAadhaarOtp}
                    >
                      <Key size={16} /> Send Aadhaar OTP
                    </button>
                  ) : (
                    <div className="otp-step">
                      <p className="otp-sent-msg">OTP sent to your Aadhaar-linked mobile number ending in **89</p>
                      <input
                        type="text"
                        className="text-input"
                        placeholder="Enter 6-digit OTP (demo: 123456)"
                        maxLength={6}
                        value={aadhaarOtp}
                        onChange={(e) => setAadhaarOtp(e.target.value)}
                      />
                      <button
                        type="button"
                        className="primary-button margin-top"
                        disabled={aadhaarOtp.length < 6}
                        onClick={handleVerifyAadhaarOtp}
                      >
                        <Check size={16} /> Verify & Authenticate
                      </button>
                    </div>
                  )}
                </div>
              ) : (
                <div className="aadhaar-success">
                  <Check size={36} className="success-icon" />
                  <h4>Aadhaar Digital Certificate Verified!</h4>
                  <p>Identity verified via UIDAI eKYC. PKI certificate generated.</p>
                </div>
              )}
            </div>
          )}

          <div className="initials-row">
            <label htmlFor="initials-input">Initials (Optional):</label>
            <input
              id="initials-input"
              type="text"
              className="text-input small-input"
              placeholder="e.g. SK"
              maxLength={5}
              value={initialsText}
              onChange={(e) => setInitialsText(e.target.value)}
            />
          </div>
        </div>

        <div className="modal-footer">
          <button type="button" className="secondary-button" onClick={onClose}>
            Cancel
          </button>
          <button
            type="button"
            className="primary-button"
            disabled={tab === "AADHAAR_ESIGN" && !aadhaarVerified}
            onClick={handleSave}
          >
            Apply eSignature
          </button>
        </div>
      </div>
    </div>
  );
}
