"use client";

import { FormEvent, useState } from "react";
import { Building2 } from "lucide-react";
import { register } from "../../lib/api";
import { storeSession } from "../../lib/session";

export default function RegisterPage() {
  const [organizationName, setOrganizationName] = useState("");
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [mobile, setMobile] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setLoading(true);
    setError("");

    try {
      const response = await register({ organizationName, fullName, email, mobile, password });
      storeSession(response);
      window.location.href = "/";
    } catch {
      setError("Registration failed. Try a different email or check the required fields.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="auth-page">
      <form className="form-panel" onSubmit={submit}>
        <div className="form-brand">
          <Building2 size={24} />
          <span>Sofzenix eSign</span>
        </div>
        <h1>Create organization</h1>
        <label>
          Organization
          <input value={organizationName} onChange={(event) => setOrganizationName(event.target.value)} required />
        </label>
        <label>
          Full name
          <input value={fullName} onChange={(event) => setFullName(event.target.value)} required />
        </label>
        <label>
          Email
          <input value={email} onChange={(event) => setEmail(event.target.value)} type="email" required />
        </label>
        <label>
          Mobile
          <input value={mobile} onChange={(event) => setMobile(event.target.value)} />
        </label>
        <label>
          Password
          <input value={password} onChange={(event) => setPassword(event.target.value)} type="password" minLength={8} required />
        </label>
        {error ? <p className="form-error">{error}</p> : null}
        <button type="submit" disabled={loading}>{loading ? "Creating..." : "Create account"}</button>
        <a href="/login">Sign in instead</a>
      </form>
    </main>
  );
}
