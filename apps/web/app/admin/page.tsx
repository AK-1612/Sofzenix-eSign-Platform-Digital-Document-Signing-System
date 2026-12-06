"use client";

import { FormEvent, useEffect, useState } from "react";
import { Activity, Building2, FileText, Megaphone, RefreshCw, ShieldCheck, UserPlus, Users } from "lucide-react";
import {
  AdminOverview,
  AuditLogEntry,
  BannerSummary,
  createAdminBanner,
  createAdminUser,
  deactivateAdminBanner,
  DocumentSummary,
  fetchAdminAuditLogs,
  fetchAdminBanners,
  fetchAdminDocuments,
  fetchAdminOverview,
  fetchAdminUsers,
  updateAdminUserRole,
  updateAdminUserStatus,
  UserSummary
} from "../../lib/api";
import { getAccessToken, getStoredUser } from "../../lib/session";
import AppShell from "../../components/AppShell";

const ADMIN_ROLES = new Set(["SUPER_ADMIN", "ORGANIZATION_ADMIN"]);
const ASSIGNABLE_ROLES = ["ORGANIZATION_ADMIN", "BUSINESS_USER", "INDIVIDUAL_USER", "API_CLIENT"];

export default function AdminPage() {
  const [token, setToken] = useState<string | null>(null);
  const [currentUserId, setCurrentUserId] = useState<string | null>(null);
  const [users, setUsers] = useState<UserSummary[]>([]);
  const [overview, setOverview] = useState<AdminOverview | null>(null);
  const [adminDocs, setAdminDocs] = useState<DocumentSummary[]>([]);
  const [auditLogs, setAuditLogs] = useState<AuditLogEntry[]>([]);
  const [banners, setBanners] = useState<BannerSummary[]>([]);
  const [bannerTitle, setBannerTitle] = useState("");
  const [bannerMessage, setBannerMessage] = useState("");
  const [status, setStatus] = useState("Loading users...");
  const [unauthorized, setUnauthorized] = useState(false);

  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [role, setRole] = useState("BUSINESS_USER");
  const [creating, setCreating] = useState(false);

  useEffect(() => {
    const accessToken = getAccessToken();
    const currentUser = getStoredUser();
    setToken(accessToken);
    setCurrentUserId(currentUser?.id ?? null);

    if (!accessToken) {
      setStatus("Sign in to access admin controls.");
      return;
    }

    if (currentUser && !ADMIN_ROLES.has(currentUser.role)) {
      setUnauthorized(true);
      setStatus("You need an admin role to access this page.");
      return;
    }

    load(accessToken);
  }, []);

  async function load(accessToken: string | null = token) {
    if (!accessToken) return;
    try {
      const [list, ov, docs, logs, bnrs] = await Promise.all([
        fetchAdminUsers(accessToken),
        fetchAdminOverview(accessToken),
        fetchAdminDocuments(accessToken),
        fetchAdminAuditLogs(accessToken),
        fetchAdminBanners(accessToken)
      ]);
      setUsers(list);
      setOverview(ov);
      setAdminDocs(docs);
      setAuditLogs(logs);
      setBanners(bnrs);
      setStatus(`${list.length} user(s) in ${ov.organizationName}.`);
    } catch (err: unknown) {
      if (err instanceof Error && err.message.includes("403")) {
        setUnauthorized(true);
        setStatus("Access denied. Admin role required.");
      } else {
        setStatus("Unable to load users.");
      }
    }
  }

  async function handleCreateUser(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!token) return;
    setCreating(true);
    setStatus("Creating user...");
    try {
      const created = await createAdminUser(token, { fullName, email, password, role });
      setUsers((prev) => [created, ...prev]);
      setFullName("");
      setEmail("");
      setPassword("");
      setStatus(`Added ${created.fullName} (${created.role}).`);
    } catch {
      setStatus("Unable to create user. Check email uniqueness and password length (min 8 chars).");
    } finally {
      setCreating(false);
    }
  }

  async function handleCreateBanner(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!token || !bannerTitle.trim() || !bannerMessage.trim()) return;
    try {
      const created = await createAdminBanner(token, bannerTitle, bannerMessage);
      setBanners((prev) => [created, ...prev]);
      setBannerTitle("");
      setBannerMessage("");
      setStatus("Published organization banner.");
    } catch {
      setStatus("Unable to publish banner.");
    }
  }

  async function handleDeactivateBanner(id: string) {
    if (!token) return;
    try {
      await deactivateAdminBanner(token, id);
      setBanners((prev) => prev.map((b) => (b.id === id ? { ...b, active: false } : b)));
      setStatus("Banner deactivated.");
    } catch {
      setStatus("Unable to deactivate banner.");
    }
  }

  async function handleRoleChange(userId: string, nextRole: string) {
    if (!token) return;
    try {
      const updated = await updateAdminUserRole(token, userId, nextRole);
      setUsers((prev) => prev.map((u) => (u.id === userId ? updated : u)));
      setStatus(`Updated role for ${updated.fullName} to ${updated.role}.`);
    } catch {
      setStatus("Unable to update user role.");
    }
  }

  async function handleStatusToggle(user: UserSummary) {
    if (!token) return;
    const nextStatus = user.status === "ACTIVE" ? "SUSPENDED" : "ACTIVE";
    try {
      const updated = await updateAdminUserStatus(token, user.id, nextStatus);
      setUsers((prev) => prev.map((u) => (u.id === user.id ? updated : u)));
      setStatus(`${updated.fullName} is now ${updated.status}.`);
    } catch {
      setStatus("Unable to update user status.");
    }
  }

  return (
    <AppShell>
      <section className="workspace">
        <header className="topbar">
          <div>
            <p className="eyebrow">Admin</p>
            <h1>Platform administration</h1>
          </div>
          <div className="topbar-actions">
            {!unauthorized && (
              <button className="icon-button" onClick={() => load()} aria-label="Refresh users">
                <RefreshCw size={18} />
              </button>
            )}
          </div>
        </header>

        <p className="status-line">{status}</p>

        {unauthorized ? (
          <div className="panel" style={{ display: "flex", gap: "12px", alignItems: "center" }}>
            <ShieldCheck size={24} style={{ color: "var(--accent)" }} />
            <p style={{ margin: 0 }}>
              This section is restricted to Organization Admins and Super Admins.
              Contact your platform administrator to request elevated access.
            </p>
          </div>
        ) : (
          <div style={{ display: "grid", gap: "14px" }}>
            <form className="panel form-grid" onSubmit={handleCreateUser}>
              <div className="panel-header">
                <h2>Add Organization User</h2>
                <UserPlus size={18} />
              </div>
              <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(180px, 1fr))", gap: "12px" }}>
                <label>
                  Full name
                  <input value={fullName} onChange={(e) => setFullName(e.target.value)} required />
                </label>
                <label>
                  Email
                  <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
                </label>
                <label>
                  Temporary password
                  <input type="password" minLength={8} value={password} onChange={(e) => setPassword(e.target.value)} required />
                </label>
                <label>
                  Role
                  <select value={role} onChange={(e) => setRole(e.target.value)}>
                    {ASSIGNABLE_ROLES.map((r) => (
                      <option key={r} value={r}>{formatRole(r)}</option>
                    ))}
                  </select>
                </label>
              </div>
              <button type="submit" disabled={!token || creating} style={{ justifySelf: "start" }}>
                <UserPlus size={16} />
                {creating ? "Adding..." : "Add user"}
              </button>
            </form>

            <section className="panel">
              <div className="panel-header">
                <h2>Organization Users</h2>
                <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
                  <Users size={18} />
                  <span className="pill">{users.length}</span>
                </div>
              </div>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Name</th>
                      <th>Email</th>
                      <th>Role</th>
                      <th>Status</th>
                      <th>Joined</th>
                      <th>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {users.map((user) => (
                      <tr key={user.id}>
                        <td>{user.fullName}</td>
                        <td>{user.email}</td>
                        <td>
                          {user.role === "SUPER_ADMIN" ? (
                            <span className={`role-badge role-${user.role.toLowerCase()}`}>
                              {formatRole(user.role)}
                            </span>
                          ) : (
                            <select
                              value={user.role}
                              onChange={(e) => handleRoleChange(user.id, e.target.value)}
                              aria-label={`Role for ${user.fullName}`}
                            >
                              {ASSIGNABLE_ROLES.map((r) => (
                                <option key={r} value={r}>{formatRole(r)}</option>
                              ))}
                            </select>
                          )}
                        </td>
                        <td>
                          <span className={`status-badge status-${user.status.toLowerCase()}`}>
                            {user.status}
                          </span>
                        </td>
                        <td>{new Date(user.createdAt).toLocaleDateString()}</td>
                        <td>
                          {user.id !== currentUserId && (
                            <button
                              type="button"
                              className="text-button"
                              onClick={() => handleStatusToggle(user)}
                            >
                              {user.status === "ACTIVE" ? "Suspend" : "Activate"}
                            </button>
                          )}
                        </td>
                      </tr>
                    ))}
                    {!users.length && (
                      <tr>
                        <td colSpan={6}>No users found.</td>
                      </tr>
                    )}
                  </tbody>
                </table>
              </div>
            </section>

            {overview && (
              <section className="panel" style={{ marginTop: "1rem" }}>
                <div className="panel-header">
                  <h2><Building2 size={18} style={{ verticalAlign: "middle", marginRight: 8 }} />Organization & API Usage Monitoring</h2>
                  <span className="status-badge status-active">{overview.organizationStatus}</span>
                </div>
                <div className="metrics-grid">
                  <article className="metric-card"><span>Organization</span><strong>{overview.organizationName}</strong></article>
                  <article className="metric-card"><span>Total Users</span><strong>{overview.totalUsers}</strong></article>
                  <article className="metric-card"><span>Documents</span><strong>{overview.totalDocuments}</strong></article>
                  <article className="metric-card"><span>Active API Keys</span><strong>{overview.activeApiKeys}</strong></article>
                  <article className="metric-card"><span>Active Webhooks</span><strong>{overview.activeWebhooks}</strong></article>
                  <article className="metric-card"><span>Audit Events</span><strong>{overview.totalAuditEvents}</strong></article>
                </div>
              </section>
            )}

            <section className="content-grid" style={{ marginTop: "1rem" }}>
              <div className="panel">
                <div className="panel-header">
                  <h2><Megaphone size={18} style={{ verticalAlign: "middle", marginRight: 8 }} />CMS & Banner Management</h2>
                </div>
                <form className="stack-form" onSubmit={handleCreateBanner}>
                  <label>
                    Banner Title
                    <input value={bannerTitle} onChange={(e) => setBannerTitle(e.target.value)} required placeholder="Scheduled Maintenance / Policy Update" />
                  </label>
                  <label>
                    Message
                    <input value={bannerMessage} onChange={(e) => setBannerMessage(e.target.value)} required placeholder="Announcement shown on all user dashboards" />
                  </label>
                  <button type="submit">Publish Banner</button>
                </form>
                <div className="table-wrap" style={{ marginTop: "1rem" }}>
                  <table>
                    <thead><tr><th>Title</th><th>Status</th><th>Action</th></tr></thead>
                    <tbody>
                      {banners.map((b) => (
                        <tr key={b.id}>
                          <td><strong>{b.title}</strong><div style={{ fontSize: "0.85em", color: "var(--muted)" }}>{b.message}</div></td>
                          <td><span className={`status-badge status-${b.active ? "active" : "archived"}`}>{b.active ? "Active" : "Inactive"}</span></td>
                          <td>
                            {b.active && (
                              <button type="button" className="text-button" onClick={() => handleDeactivateBanner(b.id)}>
                                Deactivate
                              </button>
                            )}
                          </td>
                        </tr>
                      ))}
                      {!banners.length && <tr><td colSpan={3}>No banners published.</td></tr>}
                    </tbody>
                  </table>
                </div>
              </div>

              <div className="panel">
                <div className="panel-header">
                  <h2><FileText size={18} style={{ verticalAlign: "middle", marginRight: 8 }} />Document Monitoring</h2>
                  <span className="pill">{adminDocs.length}</span>
                </div>
                <div className="table-wrap">
                  <table>
                    <thead><tr><th>File</th><th>Status</th><th>Version</th></tr></thead>
                    <tbody>
                      {adminDocs.slice(0, 8).map((d) => (
                        <tr key={d.id}>
                          <td>{d.fileName}</td>
                          <td><span className={`status-badge status-${d.status.toLowerCase()}`}>{d.status}</span></td>
                          <td>v{d.version}</td>
                        </tr>
                      ))}
                      {!adminDocs.length && <tr><td colSpan={3}>No documents yet.</td></tr>}
                    </tbody>
                  </table>
                </div>
              </div>
            </section>

            <section className="panel" style={{ marginTop: "1rem" }}>
              <div className="panel-header">
                <h2><Activity size={18} style={{ verticalAlign: "middle", marginRight: 8 }} />Organization Audit Logs</h2>
                <span className="pill">{auditLogs.length}</span>
              </div>
              <div className="table-wrap">
                <table>
                  <thead><tr><th>Event</th><th>Resource</th><th>IP Address</th><th>Timestamp</th></tr></thead>
                  <tbody>
                    {auditLogs.slice(0, 15).map((log) => (
                      <tr key={log.id}>
                        <td>{log.eventType}</td>
                        <td>{log.resourceType} ({log.resourceId?.slice(0, 8) ?? "—"})</td>
                        <td>{log.ipAddress ?? "—"}</td>
                        <td>{new Date(log.createdAt).toLocaleString()}</td>
                      </tr>
                    ))}
                    {!auditLogs.length && <tr><td colSpan={4}>No audit logs recorded yet.</td></tr>}
                  </tbody>
                </table>
              </div>
            </section>
          </div>
        )}
      </section>
    </AppShell>
  );
}

function formatRole(role: string) {
  return role
    .split("_")
    .map((word) => word.charAt(0) + word.slice(1).toLowerCase())
    .join(" ");
}
