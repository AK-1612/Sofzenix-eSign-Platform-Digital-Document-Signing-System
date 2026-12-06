"use client";

import { useEffect, useState } from "react";
import AppShell from "../../components/AppShell";
import { Copy, KeyRound, Plus, Trash2, Webhook } from "lucide-react";
import {
  ApiKeySummary,
  createApiKey,
  createWebhook,
  deleteWebhook,
  fetchApiKeys,
  fetchWebhooks,
  revokeApiKey,
  WebhookSummary
} from "../../lib/api";
import { getAccessToken } from "../../lib/session";

export default function ApiKeysPage() {
  const [token, setToken] = useState<string | null>(null);
  const [keys, setKeys] = useState<ApiKeySummary[]>([]);
  const [webhooks, setWebhooks] = useState<WebhookSummary[]>([]);
  const [newKeyName, setNewKeyName] = useState("");
  const [newWebhookUrl, setNewWebhookUrl] = useState("");
  const [revealedKey, setRevealedKey] = useState<string | null>(null);
  const [status, setStatus] = useState("Loading developer credentials...");

  useEffect(() => {
    const accessToken = getAccessToken();
    setToken(accessToken);
    if (!accessToken) {
      setStatus("Sign in to manage API keys and webhooks.");
      return;
    }
    loadAll(accessToken);
  }, []);

  async function loadAll(accessToken = token) {
    if (!accessToken) return;
    try {
      const [keyList, webhookList] = await Promise.all([
        fetchApiKeys(accessToken),
        fetchWebhooks(accessToken)
      ]);
      setKeys(keyList);
      setWebhooks(webhookList);
      setStatus("");
    } catch {
      setStatus("Unable to load API keys and webhooks.");
    }
  }

  async function handleCreateApiKey() {
    if (!newKeyName.trim() || !token) return;
    try {
      const created = await createApiKey(token, newKeyName.trim());
      setKeys((prev) => [created, ...prev]);
      setRevealedKey(created.fullKey ?? null);
      setNewKeyName("");
      setStatus("New API key generated. Copy the full secret now — it will not be shown again.");
    } catch {
      setStatus("Failed to create API key.");
    }
  }

  async function handleRevokeKey(id: string) {
    if (!token) return;
    try {
      await revokeApiKey(token, id);
      setKeys((prev) => prev.filter((k) => k.id !== id));
      setStatus("API key revoked.");
    } catch {
      setStatus("Failed to revoke API key.");
    }
  }

  async function handleCreateWebhook() {
    if (!newWebhookUrl.trim() || !token) return;
    try {
      const created = await createWebhook(token, newWebhookUrl.trim(), [
        "document.signed",
        "document.completed",
        "document.rejected"
      ]);
      setWebhooks((prev) => [created, ...prev]);
      setNewWebhookUrl("");
      setStatus("Webhook subscription registered.");
    } catch {
      setStatus("Failed to register webhook.");
    }
  }

  async function handleDeleteWebhook(id: string) {
    if (!token) return;
    try {
      await deleteWebhook(token, id);
      setWebhooks((prev) => prev.filter((w) => w.id !== id));
      setStatus("Webhook subscription removed.");
    } catch {
      setStatus("Failed to remove webhook.");
    }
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

        {revealedKey && (
          <div className="panel" style={{ marginBottom: 14, borderColor: "var(--accent)" }}>
            <div className="panel-header">
              <h2>New Secret Key (shown once)</h2>
              <button
                type="button"
                className="text-button"
                onClick={() => {
                  navigator.clipboard?.writeText(revealedKey);
                  setStatus("API key copied to clipboard.");
                }}
              >
                <Copy size={14} /> Copy
              </button>
            </div>
            <code className="mono-text" style={{ wordBreak: "break-all" }}>{revealedKey}</code>
          </div>
        )}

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
              <button
                className="panel-action"
                style={{ background: "var(--accent)", borderColor: "var(--accent)", color: "#fff" }}
                disabled={!token || !newKeyName.trim()}
                onClick={handleCreateApiKey}
              >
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
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {keys.map((k) => (
                  <tr key={k.id}>
                    <td><strong>{k.name}</strong></td>
                    <td><code className="mono-text">{k.keyPrefix}</code></td>
                    <td>{new Date(k.createdAt).toLocaleDateString()}</td>
                    <td><span className="status-badge status-active">{k.active ? "Active" : "Revoked"}</span></td>
                    <td>
                      <button type="button" className="table-action" title="Revoke key" onClick={() => handleRevokeKey(k.id)}>
                        <Trash2 size={15} />
                      </button>
                    </td>
                  </tr>
                ))}
                {!keys.length && <tr><td colSpan={5}>No API keys yet.</td></tr>}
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
              <button
                className="panel-action"
                style={{ background: "var(--accent)", borderColor: "var(--accent)", color: "#fff" }}
                disabled={!token || !newWebhookUrl.trim()}
                onClick={handleCreateWebhook}
              >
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
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {webhooks.map((wh) => (
                  <tr key={wh.id}>
                    <td><code className="mono-text">{wh.targetUrl}</code></td>
                    <td>{wh.events.join(", ")}</td>
                    <td><code className="mono-text">{wh.secretKey}</code></td>
                    <td><span className="status-badge status-active">{wh.active ? "Active" : "Inactive"}</span></td>
                    <td>
                      <button type="button" className="table-action" title="Remove webhook" onClick={() => handleDeleteWebhook(wh.id)}>
                        <Trash2 size={15} />
                      </button>
                    </td>
                  </tr>
                ))}
                {!webhooks.length && <tr><td colSpan={5}>No webhooks registered yet.</td></tr>}
              </tbody>
            </table>
          </div>
        </div>

        <div className="panel" style={{ marginTop: "1rem" }}>
          <div className="panel-header">
            <h2>OAuth 2.0 Client Credentials & SDK Quickstart</h2>
          </div>
          <p style={{ color: "var(--muted)", marginBottom: "0.75rem" }}>
            Exchange any active API key for a short-lived OAuth 2.0 Bearer token via <code>POST /api/v1/oauth/token</code> or inspect the OpenAPI spec in <code>/swagger-ui.html</code>.
          </p>
          <pre style={{ background: "rgba(15,23,42,0.06)", padding: "0.75rem", borderRadius: 8, overflowX: "auto", fontSize: "0.82rem" }}>
{`curl -X POST http://localhost:8080/api/v1/oauth/token \\
  -H "Content-Type: application/json" \\
  -d '{"grantType":"client_credentials","clientId":"sfx_...","clientSecret":"<YOUR_API_KEY>"}'`}
          </pre>
        </div>
      </section>
    </AppShell>
  );
}
