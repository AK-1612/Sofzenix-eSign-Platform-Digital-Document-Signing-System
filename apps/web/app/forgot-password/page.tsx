"use client";

import { FormEvent, useState } from "react";
import { KeyRound } from "lucide-react";
import { forgotPassword, resetPassword } from "../../lib/api";

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState("");
  const [token, setToken] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [step, setStep] = useState<"REQUEST" | "RESET" | "DONE">("REQUEST");
  const [info, setInfo] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  async function handleRequest(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setLoading(true);
    setError("");
    try {
      const res = await forgotPassword(email);
      setInfo(res.devCode ? `${res.message} (Dev token: ${res.devCode})` : res.message);
      setStep("RESET");
    } catch {
      setError("Unable to send reset token. Check the email address.");
    } finally {
      setLoading(false);
    }
  }

  async function handleReset(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setLoading(true);
    setError("");
    try {
      await resetPassword(email, token, newPassword);
      setInfo("Password updated. You can now sign in.");
      setStep("DONE");
    } catch {
      setError("Invalid or expired reset token.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="auth-page">
      {step === "REQUEST" && (
        <form className="form-panel" onSubmit={handleRequest}>
          <div className="form-brand">
            <KeyRound size={24} />
            <span>Sofzenix eSign</span>
          </div>
          <h1>Reset password</h1>
          <label>
            Account Email
            <input value={email} onChange={(e) => setEmail(e.target.value)} type="email" required />
          </label>
          {error ? <p className="form-error">{error}</p> : null}
          <button type="submit" disabled={loading}>{loading ? "Sending..." : "Send reset token"}</button>
          <a href="/login">Back to sign in</a>
        </form>
      )}

      {step === "RESET" && (
        <form className="form-panel" onSubmit={handleReset}>
          <div className="form-brand">
            <KeyRound size={24} />
            <span>Sofzenix eSign</span>
          </div>
          <h1>Set new password</h1>
          {info ? <p className="status-line">{info}</p> : null}
          <label>
            Reset Token
            <input value={token} onChange={(e) => setToken(e.target.value)} required />
          </label>
          <label>
            New Password
            <input value={newPassword} onChange={(e) => setNewPassword(e.target.value)} type="password" minLength={8} required />
          </label>
          {error ? <p className="form-error">{error}</p> : null}
          <button type="submit" disabled={loading}>{loading ? "Updating..." : "Update password"}</button>
          <a href="/login">Back to sign in</a>
        </form>
      )}

      {step === "DONE" && (
        <div className="form-panel">
          <div className="form-brand">
            <KeyRound size={24} />
            <span>Sofzenix eSign</span>
          </div>
          <h1>Password updated</h1>
          <p className="status-line">{info}</p>
          <a href="/login">Proceed to sign in</a>
        </div>
      )}
    </main>
  );
}
