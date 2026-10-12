"use client";

import { FormEvent, useEffect, useState } from "react";
import { Archive, FileClock, Pencil, Plus, RefreshCw, X } from "lucide-react";
import {
  archiveTemplate,
  createTemplate,
  fetchTemplates,
  TemplateSummary,
  updateTemplate
} from "../../lib/api";
import { getAccessToken } from "../../lib/session";
import AppShell from "../../components/AppShell";

const CATEGORIES = ["Agreement", "NDA", "Offer Letter", "HR Document", "Legal Contract", "Other"];

export default function TemplatesPage() {
  const [token, setToken] = useState<string | null>(null);
  const [templates, setTemplates] = useState<TemplateSummary[]>([]);
  const [status, setStatus] = useState("Loading templates...");
  const [submitting, setSubmitting] = useState(false);

  // Form state
  const [editing, setEditing] = useState<TemplateSummary | null>(null);
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [category, setCategory] = useState("");

  useEffect(() => {
    const accessToken = getAccessToken();
    setToken(accessToken);
    if (!accessToken) {
      setStatus("Sign in to manage templates.");
      return;
    }
    load(accessToken);
  }, []);

  async function load(accessToken: string | null = token) {
    if (!accessToken) return;
    try {
      const list = await fetchTemplates(accessToken);
      setTemplates(list);
      setStatus(list.length ? "Templates synced." : "No templates yet.");
    } catch {
      setStatus("Unable to load templates.");
    }
  }

  function startEdit(template: TemplateSummary) {
    setEditing(template);
    setName(template.name);
    setDescription(template.description ?? "");
    setCategory(template.category ?? "");
  }

  function cancelEdit() {
    setEditing(null);
    setName("");
    setDescription("");
    setCategory("");
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!token) return;
    setSubmitting(true);
    setStatus(editing ? "Updating template..." : "Creating template...");
    try {
      if (editing) {
        await updateTemplate(token, editing.id, { name, description, category });
      } else {
        await createTemplate(token, { name, description, category });
      }
      cancelEdit();
      await load(token);
    } catch {
      setStatus("Operation failed. Check your input and try again.");
    } finally {
      setSubmitting(false);
    }
  }

  async function archive(id: string) {
    if (!token) return;
    setStatus("Archiving template...");
    try {
      await archiveTemplate(token, id);
      await load(token);
    } catch {
      setStatus("Archive failed.");
    }
  }

  return (
    <AppShell>
      <section className="workspace">
        <header className="topbar">
          <div>
            <p className="eyebrow">Templates</p>
            <h1>Reusable templates</h1>
          </div>
          <div className="topbar-actions">
            <button className="icon-button" onClick={() => load()} aria-label="Refresh templates">
              <RefreshCw size={18} />
            </button>
          </div>
        </header>

        <p className="status-line">{status}</p>

        <section className="content-grid">
          <form className="panel form-grid" onSubmit={submit} style={{ alignContent: "start" }}>
            <div className="panel-header">
              <h2>{editing ? "Edit Template" : "New Template"}</h2>
              {editing
                ? <button type="button" className="icon-button" onClick={cancelEdit} aria-label="Cancel edit"><X size={16} /></button>
                : <FileClock size={20} />}
            </div>

            <label>
              Template name
              <input
                value={name}
                onChange={(e) => setName(e.target.value)}
                placeholder="e.g. Standard NDA"
                required
                maxLength={300}
              />
            </label>

            <label>
              Category
              <select value={category} onChange={(e) => setCategory(e.target.value)}>
                <option value="">— select category —</option>
                {CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
              </select>
            </label>

            <label>
              Description
              <textarea
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                placeholder="Describe when and how this template is used"
                maxLength={2000}
                rows={4}
                style={{ padding: "10px 12px", border: "1px solid var(--line)", borderRadius: "8px", resize: "vertical", font: "inherit" }}
              />
            </label>

            <button type="submit" disabled={!token || submitting || !name.trim()}>
              {editing ? <Pencil size={16} /> : <Plus size={16} />}
              {submitting ? "Saving..." : editing ? "Save changes" : "Create template"}
            </button>
          </form>

          <div className="panel">
            <div className="panel-header">
              <h2>Active Templates</h2>
              <span className="pill">{templates.length}</span>
            </div>
            <div className="stack-list">
              {templates.map((template) => (
                <article className="list-card" key={template.id}>
                  <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", gap: "10px" }}>
                    <div>
                      <strong>{template.name}</strong>
                      {template.category && <span>{template.category}</span>}
                      {template.description && (
                        <p style={{ margin: "4px 0 0", fontSize: "13px", color: "var(--muted)" }}>
                          {template.description}
                        </p>
                      )}
                    </div>
                    <div style={{ display: "flex", gap: "6px", flexShrink: 0 }}>
                      <button
                        type="button"
                        className="icon-button"
                        onClick={() => startEdit(template)}
                        aria-label={`Edit ${template.name}`}
                        style={{ minHeight: "34px", width: "34px" }}
                      >
                        <Pencil size={14} />
                      </button>
                      <button
                        type="button"
                        className="icon-button"
                        onClick={() => archive(template.id)}
                        aria-label={`Archive ${template.name}`}
                        style={{ minHeight: "34px", width: "34px" }}
                      >
                        <Archive size={14} />
                      </button>
                    </div>
                  </div>
                  <time style={{ fontSize: "12px", color: "var(--muted)" }}>
                    Created {new Date(template.createdAt).toLocaleDateString()}
                  </time>
                </article>
              ))}
              {!templates.length && <p>No templates yet. Create one to get started.</p>}
            </div>
          </div>
        </section>
      </section>
    </AppShell>
  );
}
