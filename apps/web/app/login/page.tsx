"use client";

import { FormEvent, Suspense, useState } from "react";
import { useSearchParams } from "next/navigation";
import { FileSignature } from "lucide-react";
import { login } from "../../lib/api";
import { storeSession } from "../../lib/session";

function LoginForm() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [otpCode, setOtpCode] = useState("");
  const [mfaRequired, setMfaRequired] = useState(false);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const searchParams = useSearchParams();

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setLoading(true);
    setError("");

    try {
      const response = await login({
        email,
        password,
        otpCode: mfaRequired ? otpCode : undefined
      });
      if (response.mfaRequired) {
        setMfaRequired(true);
        return;
      }
      storeSession(response);
      const next = searchParams.get("next") ?? "/";
      window.location.href = next;
    } catch {
      setError(mfaRequired ? "Invalid or expired MFA code." : "Login failed. Check the email and password.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <form className="form-panel" onSubmit={submit}>
      <div className="form-brand">
        <FileSignature size={24} />
        <span>Sofzenix eSign</span>
      </div>
      <h1>{mfaRequired ? "MFA Verification" : "Sign in"}</h1>
      <label>
        Email
        <input value={email} onChange={(e) => setEmail(e.target.value)} type="email" required disabled={mfaRequired} />
      </label>
      <label>
        Password
        <input value={password} onChange={(e) => setPassword(e.target.value)} type="password" required disabled={mfaRequired} />
      </label>
      {mfaRequired && (
        <label>
          6-Digit MFA Code (sent to your email)
          <input
            value={otpCode}
            onChange={(e) => setOtpCode(e.target.value)}
            placeholder="123456"
            maxLength={6}
            required
          />
        </label>
      )}
      {error ? <p className="form-error">{error}</p> : null}
      <button type="submit" disabled={loading}>
        {loading ? "Verifying..." : mfaRequired ? "Verify & Sign in" : "Sign in"}
      </button>
      <a href="/forgot-password">Forgot password?</a>
      <a href="/register">Create an organization account</a>
    </form>
  );
}

export default function LoginPage() {
  return (
    <main className="auth-page">
      <Suspense fallback={<div className="form-panel" />}>
        <LoginForm />
      </Suspense>
    </main>
  );
}
