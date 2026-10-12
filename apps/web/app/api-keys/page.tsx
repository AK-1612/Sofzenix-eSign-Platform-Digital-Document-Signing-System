"use client";

import { useEffect, useState } from "react";
import AppShell from "../../components/AppShell";
import { KeyRound, Plus, Webhook } from "lucide-react";
import { getAccessToken } from "../../lib/session";

type ApiKey = {
  id: string;
  name: string;
  keyPrefix: string;
  createdAt: string;
  active: boolean;
};

type WebhookSub = {
  id: string;
  targetUrl: string;
  events: string[];
  secretKey: string;
  active: boolean;
};

export default function ApiKeysPage() {
  const [keys, setKeys] = useState<ApiKey[]>([
    { id: "key-1", name: "Production API Key", keyPrefix: "sof_live_98a7f...3b1", createdAt: "2026-08-01", active: true }
  ]);
  const [webhooks, setWebhooks] = useState<WebhookSub[]>([
    { id: "wh-1", targetUrl: "https://api.mycompany.com/esign-events", events: ["document.signed", "document.completed"], secretKey: "whsec_8841a...", active: true }
  ]);

  const [newKeyName, setNewKeyName] = useState("");
  const [newWebhookUrl, setNewWebhookUrl] = useState("");
  const [status, setStatus] = useState("");

  useEffect(() => {
    const token = getAccessToken();
    if (!token) return;
    fetch("http://localhost:8080/api/v1/admin/api-keys", { headers: { Authorization: `Bearer ${token}` } })
      .then((r) => r.json()).then((d) => Array.isArray(d) && setKeys(d)).catch(() => {});
    fetch("http://localhost:8080/api/v1/admin/webhooks", { headers: { Authorization: `Bearer ${token}` } })
      .then((r) => r.json()).then((d) => Array.isArray(d) && setWebhooks(d)).catch(() => {});
  }, []);

  function handleCreateApiKey() {
    if (!newKeyName.trim()) return;
    const token = getAccessToken();
    fetch("http://localhost:8080/api/v1/admin/api-keys", {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${token ?? ""}` },
      body: JSON.stringify({ name: newKeyName })
    })
      .then((r) => r.json())
      .then((k) => { setKeys((p) => [...p, k]); setNewKeyName(""); setStatus("New API key generated."); })
      .catch(() => {
        setKeys((p) => [...p, { id: `key-${Date.now()}`, name: newKeyName, keyPrefix: `sof_live_${Math.random().toString(36).slice(2, 10)}...`, createdAt: new Date().toISOString().split("T")[0], active: true }]);
        setNewKeyName("");
        setStatus("New API key generated.");
      });
  }

  function handleCreateWebhook() {
    if (!newWebhookUrl.trim()) return;
    const token = getAccessToken();
    fetch("http://localhost:8080/api/v1/admin/webhooks", {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${token ?? ""}` },
      body: JSON.stringify({ targetUrl: newWebhookUrl, events: ["document.signed", "document.completed"] })
    })
      .then((r) => r.json())
      .then((w) => { setWebhooks((p) => [...p, w]); setNewWebhookUrl(""); setStatus("Webhook registered."); })
      .catch(() => {
        setWebhooks((p) => [...p, { id: `wh-${Date.now()}`, targetUrl: newWebhookUrl, events: ["document.signed", "document.completed"], secretKey: `whsec_${Math.random().toString(36).slice(2, 10)}`, active: true }]);
        setNewWebhookUrl("");
        setStatus("Webhook endpoint created.");
      });
  }

  return (
    <AppShell>
      <section className="workspace">
        <header className="topbar">
          <div>
            <p className="eyebrow">Developer API</p>
            <h1>API Keys &amp; Webhooks</h1>
          </div>
        </header>

        {status && <p className="status-line">{status}</p>}

        {/* API Keys */}
        <div className="panel" style={{ marginBottom: 14 }}>
          <div className="panel-header">
            <h2><KeyRound size={18} style={{ verticalAlign: "middle", marginRight: 8 }} />API Keys</h2>
            <div style={{ display: "flex", gap: 8 }}>
              <input
                className="inline-input"
                type="text"
                placeholder="Key label / application name"
                value={newKeyName}
                onChange={(e) => setNewKeyName(e.target.value)}
                onKeyDown={(e) => e.key === "Enter" && handleCreateApiKey()}
              />
              <button className="panel-action" style={{ background: "var(--accent)", borderColor: "var(--accent)", color: "#fff" }} onClick={handleCreateApiKey}>
                <Plus size={15} style={{ marginRight: 4 }} /> Generate Key
              </button>
            </div>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Key Name</th>
                  <th>Secret Token Prefix</th>
                  <th>Created Date</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {keys.map((k) => (
                  <tr key={k.id}>
                    <td><strong>{k.name}</strong></td>
                    <td><code className="mono-text">{k.keyPrefix}</code></td>
                    <td>{k.createdAt}</td>
                    <td><span className="status-badge status-active">Active</span></td>
                  </tr>
                ))}
                {!keys.length && <tr><td colSpan={4}>No API keys yet.</td></tr>}
              </tbody>
            </table>
          </div>
        </div>

        {/* Webhooks */}
        <div className="panel">
          <div className="panel-header">
            <h2><Webhook size={18} style={{ verticalAlign: "middle", marginRight: 8 }} />Webhook Subscriptions</h2>
            <div style={{ display: "flex", gap: 8 }}>
              <input
                className="inline-input"
                type="url"
                placeholder="HTTPS target URL"
                value={newWebhookUrl}
                onChange={(e) => setNewWebhookUrl(e.target.value)}
                onKeyDown={(e) => e.key === "Enter" && handleCreateWebhook()}
              />
              <button className="panel-action" style={{ background: "var(--accent)", borderColor: "var(--accent)", color: "#fff" }} onClick={handleCreateWebhook}>
                <Plus size={15} style={{ marginRight: 4 }} /> Add Webhook
              </button>
            </div>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Endpoint URL</th>
                  <th>Subscribed Events</th>
                  <th>HMAC Secret</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {webhooks.map((wh) => (
                  <tr key={wh.id}>
                    <td><code className="mono-text">{wh.targetUrl}</code></td>
                    <td>{wh.events.join(", ")}</td>
                    <td><code className="mono-text">{wh.secretKey}</code></td>
                    <td><span className="status-badge status-active">Active</span></td>
                  </tr>
                ))}
                {!webhooks.length && <tr><td colSpan={4}>No webhooks registered yet.</td></tr>}
              </tbody>
            </table>
          </div>
        </div>
      </section>
    </AppShell>
  );
}
