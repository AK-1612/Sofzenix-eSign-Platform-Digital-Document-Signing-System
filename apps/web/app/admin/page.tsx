"use client";

import { useEffect, useState } from "react";
import { RefreshCw, ShieldCheck, Users } from "lucide-react";
import { fetchAdminUsers, UserSummary } from "../../lib/api";
import { getAccessToken, getStoredUser } from "../../lib/session";
import AppShell from "../../components/AppShell";

const ADMIN_ROLES = new Set(["SUPER_ADMIN", "ORGANIZATION_ADMIN"]);

export default function AdminPage() {
  const [token, setToken] = useState<string | null>(null);
  const [users, setUsers] = useState<UserSummary[]>([]);
  const [status, setStatus] = useState("Loading users...");
  const [unauthorized, setUnauthorized] = useState(false);

  useEffect(() => {
    const accessToken = getAccessToken();
    const currentUser = getStoredUser();
    setToken(accessToken);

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
      const list = await fetchAdminUsers(accessToken);
      setUsers(list);
      setStatus(`${list.length} user(s) in your organization.`);
    } catch (err: unknown) {
      if (err instanceof Error && err.message.includes("403")) {
        setUnauthorized(true);
        setStatus("Access denied. Admin role required.");
      } else {
        setStatus("Unable to load users.");
      }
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
                    <th>Mobile</th>
                    <th>Role</th>
                    <th>Status</th>
                    <th>Joined</th>
                  </tr>
                </thead>
                <tbody>
                  {users.map((user) => (
                    <tr key={user.id}>
                      <td>{user.fullName}</td>
                      <td>{user.email}</td>
                      <td>{user.mobile ?? "—"}</td>
                      <td>
                        <span className={`role-badge role-${user.role.toLowerCase()}`}>
                          {formatRole(user.role)}
                        </span>
                      </td>
                      <td>
                        <span className={`status-badge status-${user.status.toLowerCase()}`}>
                          {user.status}
                        </span>
                      </td>
                      <td>{new Date(user.createdAt).toLocaleDateString()}</td>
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
