"use client";

import { FormEvent, useEffect, useState } from "react";
import { MailCheck, PhoneCall, ShieldCheck } from "lucide-react";
import AppShell from "../../components/AppShell";
import { fetchProfile, sendOtp, toggleMfa, UserProfile, verifyOtp } from "../../lib/api";
import { getAccessToken } from "../../lib/session";

export default function SecurityPage() {
  const [token, setToken] = useState<string | null>(null);
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [status, setStatus] = useState("Loading security settings...");
  const [channel, setChannel] = useState<"EMAIL" | "MOBILE">("EMAIL");
  const [otpCode, setOtpCode] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    const accessToken = getAccessToken();
    setToken(accessToken);
    if (!accessToken) {
      setStatus("Sign in to manage OTP verification and MFA.");
      return;
    }
    fetchProfile(accessToken)
      .then((user) => {
        setProfile(user);
        setStatus("Security profile synced.");
      })
      .catch(() => setStatus("Unable to load security profile."));
  }, []);

  async function handleSendOtp(selectedChannel: "EMAIL" | "MOBILE") {
    if (!token) return;
    setBusy(true);
    setChannel(selectedChannel);
    try {
      const res = await sendOtp(token, selectedChannel);
      setStatus(res.devCode ? `${res.message}. Dev OTP: ${res.devCode}` : res.message);
    } catch {
      setStatus(`Failed to send ${selectedChannel} OTP.`);
    } finally {
      setBusy(false);
    }
  }

  async function handleVerifyOtp(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!token) return;
    setBusy(true);
    try {
      const updated = await verifyOtp(token, otpCode, channel);
      setProfile(updated);
      setOtpCode("");
      setStatus(`${channel} verified successfully.`);
    } catch {
      setStatus("Invalid or expired OTP code.");
    } finally {
      setBusy(false);
    }
  }

  async function handleToggleMfa() {
    if (!token || !profile) return;
    setBusy(true);
    try {
      const updated = await toggleMfa(token, !profile.mfaEnabled);
      setProfile(updated);
      setStatus(`Multi-factor authentication ${updated.mfaEnabled ? "enabled" : "disabled"}.`);
    } catch {
      setStatus("Unable to update MFA setting.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <AppShell>
      <section className="workspace">
        <header className="topbar">
          <div>
            <p className="eyebrow">Identity & Access</p>
            <h1>OTP Verification & MFA</h1>
          </div>
        </header>

        <p className="status-line">{status}</p>

        <section className="content-grid">
          <div className="panel">
            <div className="panel-header">
              <h2>Email & Mobile OTP Verification</h2>
              <MailCheck size={20} />
            </div>
            <div className="session-summary">
              <p>
                <strong>Email</strong>
                <span>{profile?.email ?? "—"} ({profile?.emailVerified ? "Verified" : "Unverified"})</span>
              </p>
              <p>
                <strong>Mobile</strong>
                <span>{profile?.mobileVerified ? "Verified" : "Unverified"}</span>
              </p>
            </div>
            <div style={{ display: "flex", gap: "0.75rem", marginTop: "1rem", flexWrap: "wrap" }}>
              <button type="button" onClick={() => handleSendOtp("EMAIL")} disabled={busy || !token}>
                Send Email OTP
              </button>
              <button type="button" onClick={() => handleSendOtp("MOBILE")} disabled={busy || !token}>
                <PhoneCall size={14} /> Send Mobile OTP
              </button>
            </div>
            <form onSubmit={handleVerifyOtp} style={{ marginTop: "1rem", display: "grid", gap: "0.75rem" }}>
              <label>
                Enter 6-Digit OTP ({channel})
                <input
                  value={otpCode}
                  onChange={(e) => setOtpCode(e.target.value)}
                  placeholder="123456"
                  maxLength={6}
                  required
                />
              </label>
              <button type="submit" disabled={busy || !token}>Verify OTP</button>
            </form>
          </div>

          <div className="panel">
            <div className="panel-header">
              <h2>Multi-Factor Authentication (MFA)</h2>
              <ShieldCheck size={20} />
            </div>
            <p style={{ color: "var(--muted)", marginBottom: "1rem" }}>
              When MFA is enabled, sign-ins require a 6-digit one-time verification code sent to your email.
            </p>
            <div className="session-summary">
              <p>
                <strong>MFA Status</strong>
                <span className={`status-pill ${profile?.mfaEnabled ? "completed" : "pending"}`}>
                  {profile?.mfaEnabled ? "ENABLED" : "DISABLED"}
                </span>
              </p>
            </div>
            <div style={{ marginTop: "1rem" }}>
              <button type="button" onClick={handleToggleMfa} disabled={busy || !profile}>
                {profile?.mfaEnabled ? "Disable MFA" : "Enable MFA"}
              </button>
            </div>
          </div>
        </section>
      </section>
    </AppShell>
  );
}
