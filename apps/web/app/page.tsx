"use client";

import { useEffect, useMemo, useState } from "react";
import {
  Activity,
  AlertCircle,
  Bell,
  FileCheck2,
  FileClock,
  FileSignature,
  Gauge,
  KeyRound,
  LockKeyhole,
  Search,
  ShieldCheck,
  UploadCloud,
  UsersRound
} from "lucide-react";
import { BannerSummary, DashboardSummary, fetchActiveBanners, fetchDashboardSummary, logoutSession } from "../lib/api";
import { clearSession, getAccessToken, getStoredUser, StoredUser } from "../lib/session";
import AppShell from "../components/AppShell";

const workflows = [
  "Single signer",
  "Sequential routing",
  "Parallel routing",
  "Expiry and reminders",
  "Reject, approve, comment"
];

const modules = [
  { title: "Documents", detail: "Upload, preview, search, archive, delete, and version PDF/DOCX files.", icon: UploadCloud },
  { title: "Signatures", detail: "Draw, type, upload image, initials, date stamp, seal, certificate, and QR checks.", icon: FileSignature },
  { title: "Audit Trail", detail: "Capture IP, device, browser, timestamp, history, and downloadable audit reports.", icon: Activity },
  { title: "API Access", detail: "REST APIs, API keys, OAuth, webhooks, documentation, and SDK-ready contracts.", icon: KeyRound },
  { title: "Admin", detail: "Manage users, organizations, subscriptions, notifications, CMS, and API usage.", icon: UsersRound },
  { title: "Security", detail: "TLS, JWT, RBAC, encryption, backup, retention, and virus-scan hooks.", icon: LockKeyhole }
];

const emptySummary: DashboardSummary = {
  totalDocuments: 0,
  pendingSignatures: 0,
  completedDocuments: 0,
  expiredRequests: 0,
  storageUsage: "0 B",
  recentActivities: []
};

export default function Home() {
  const [summary, setSummary] = useState<DashboardSummary>(emptySummary);
  const [banners, setBanners] = useState<BannerSummary[]>([]);
  const [searchQuery, setSearchQuery] = useState("");
  const [user, setUser] = useState<StoredUser | null>(null);
  const [status, setStatus] = useState("Loading dashboard...");

  useEffect(() => {
    const token = getAccessToken();
    const storedUser = getStoredUser();
    setUser(storedUser);

    if (!token) {
      setStatus("Sign in to load organization metrics.");
      return;
    }

    fetchDashboardSummary(token)
      .then((value) => {
        setSummary(value);
        setStatus("Dashboard synced.");
      })
      .catch(() => {
        setStatus("Unable to load dashboard. Sign in again or start the API.");
      });

    fetchActiveBanners(token)
      .then(setBanners)
      .catch(() => {});
  }, []);

  const metrics = useMemo(
    () => [
      { label: "Total documents", value: String(summary.totalDocuments), icon: FileCheck2 },
      { label: "Pending signatures", value: String(summary.pendingSignatures), icon: FileClock },
      { label: "Completed", value: String(summary.completedDocuments), icon: ShieldCheck },
      { label: "Expired requests", value: String(summary.expiredRequests), icon: AlertCircle },
      { label: "Storage used", value: summary.storageUsage, icon: Gauge }
    ],
    [summary]
  );

  async function signOut() {
    const token = getAccessToken();
    if (token) {
      await logoutSession(token);
    }
    clearSession();
    window.location.href = "/login";
  }

  return (
    <AppShell>
      <section className="workspace">
        <header className="topbar">
          <div>
            <p className="eyebrow">{user?.organizationName ?? "Platform overview"}</p>
            <h1>Document lifecycle command center</h1>
          </div>
          <div className="topbar-actions">
            <form
              className="search"
              onSubmit={(e) => {
                e.preventDefault();
                window.location.href = searchQuery.trim()
                  ? `/documents?q=${encodeURIComponent(searchQuery.trim())}`
                  : "/documents";
              }}
            >
              <Search size={16} />
              <input
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search documents, users, templates"
              />
            </form>
            <a href="/security" aria-label="Notifications & Security" className="icon-button">
              <Bell size={18} />
            </a>
            {user
              ? <button className="text-button" onClick={signOut}>Sign out</button>
              : <a className="text-button" href="/login">Sign in</a>}
          </div>
        </header>

        {banners.map((banner) => (
          <div
            key={banner.id}
            className="panel"
            style={{ marginBottom: "1rem", borderLeft: "4px solid var(--accent)" }}
          >
            <strong>{banner.title}</strong>
            <p style={{ marginTop: "0.25rem", color: "var(--muted)" }}>{banner.message}</p>
          </div>
        ))}

        <p className="status-line">{status}</p>

        <section className="metrics-grid" aria-label="Dashboard summary">
          {metrics.map((metric) => (
            <article className="metric-card" key={metric.label}>
              <metric.icon size={20} />
              <span>{metric.label}</span>
              <strong>{metric.value}</strong>
            </article>
          ))}
        </section>

        <section className="content-grid">
          <div className="panel">
            <div className="panel-header">
              <h2>Signature Workflow</h2>
              <a className="panel-action" href="/signatures">New request</a>
            </div>
            <ol className="workflow-list">
              {workflows.map((item, index) => (
                <li key={item}>
                  <span>{index + 1}</span>
                  {item}
                </li>
              ))}
            </ol>
          </div>

          <div className="panel">
            <div className="panel-header">
              <h2>Recent Activity</h2>
              <a className="panel-action" href="/documents">Upload</a>
            </div>
            <div className="activity-list">
              {summary.recentActivities.length
                ? summary.recentActivities.map((activity) => <p key={activity}>{activity}</p>)
                : <p>No activity yet.</p>}
            </div>
          </div>
        </section>

        <section className="module-grid" aria-label="Platform modules">
          {modules.map((module) => (
            <article className="module-card" key={module.title}>
              <module.icon size={20} />
              <div>
                <h3>{module.title}</h3>
                <p>{module.detail}</p>
              </div>
            </article>
          ))}
        </section>
      </section>
    </AppShell>
  );
}
