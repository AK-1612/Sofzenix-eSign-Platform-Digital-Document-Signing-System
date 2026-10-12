"use client";

import { useEffect, useState } from "react";
import AppShell from "../../components/AppShell";
import { Download, FileCheck2, FileClock, TrendingUp, XCircle } from "lucide-react";
import { getAccessToken } from "../../lib/session";

const MONTHLY_DATA = [
  { month: "Jan", total: 12, completed: 10 },
  { month: "Feb", total: 18, completed: 16 },
  { month: "Mar", total: 25, completed: 22 },
  { month: "Apr", total: 30, completed: 27 },
  { month: "May", total: 28, completed: 24 },
  { month: "Jun", total: 29, completed: 19 }
];

const MAX_VAL = Math.max(...MONTHLY_DATA.map((m) => m.total));

export default function ReportsPage() {
  const [metrics, setMetrics] = useState({ total: 142, completed: 118, pending: 19, rejected: 5 });

  useEffect(() => {
    const token = getAccessToken();
    if (!token) return;
    fetch("http://localhost:8080/api/v1/reports/summary", { headers: { Authorization: `Bearer ${token}` } })
      .then((r) => r.json())
      .then((d) => {
        if (d.totalDocuments) setMetrics({ total: d.totalDocuments, completed: d.completedSignatures, pending: d.pendingSignatures, rejected: d.rejectedRequests });
      })
      .catch(() => {});
  }, []);

  function handleExportCsv() {
    const token = getAccessToken();
    fetch("http://localhost:8080/api/v1/reports/export", { headers: { Authorization: `Bearer ${token ?? ""}` } })
      .then((r) => r.blob())
      .then((blob) => {
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement("a");
        a.href = url;
        a.download = "organization-esign-report.csv";
        a.click();
      })
      .catch(() => {});
  }

  const completionRate = metrics.total > 0 ? ((metrics.completed / metrics.total) * 100).toFixed(1) : "0.0";

  return (
    <AppShell>
      <section className="workspace">
        <header className="topbar">
          <div>
            <p className="eyebrow">Reports</p>
            <h1>Analytics &amp; Reports</h1>
          </div>
          <div className="topbar-actions">
            <button className="panel-action" style={{ background: "var(--accent)", borderColor: "var(--accent)", color: "#fff", gap: 6, display: "flex", alignItems: "center" }} onClick={handleExportCsv}>
              <Download size={16} /> Export CSV
            </button>
          </div>
        </header>

        {/* Metric cards — reuse the same metrics-grid pattern from dashboard */}
        <section className="metrics-grid" aria-label="Report summary" style={{ marginBottom: 14 }}>
          <article className="metric-card">
            <FileCheck2 size={20} />
            <span>Total Volume</span>
            <strong>{metrics.total}</strong>
          </article>
          <article className="metric-card">
            <TrendingUp size={20} />
            <span>Completed</span>
            <strong style={{ color: "#059669" }}>{metrics.completed}</strong>
          </article>
          <article className="metric-card">
            <FileClock size={20} />
            <span>Pending</span>
            <strong style={{ color: "var(--warning)" }}>{metrics.pending}</strong>
          </article>
          <article className="metric-card">
            <XCircle size={20} />
            <span>Rejected</span>
            <strong style={{ color: "#b42318" }}>{metrics.rejected}</strong>
          </article>
        </section>

        {/* Chart + completion rate */}
        <div className="content-grid">
          <div className="panel">
            <div className="panel-header">
              <h2>Monthly Document Velocity</h2>
            </div>
            <div className="velocity-chart">
              {MONTHLY_DATA.map((m) => {
                const totalPct = Math.round((m.total / MAX_VAL) * 100);
                const completedPct = Math.round((m.completed / MAX_VAL) * 100);
                return (
                  <div key={m.month} className="velocity-col">
                    <div className="velocity-bars-wrap">
                      <div className="velocity-bar velocity-bar--total" style={{ height: `${totalPct}%` }} title={`Total: ${m.total}`} />
                      <div className="velocity-bar velocity-bar--completed" style={{ height: `${completedPct}%` }} title={`Completed: ${m.completed}`} />
                    </div>
                    <span className="velocity-label">{m.month}</span>
                  </div>
                );
              })}
            </div>
            <div className="chart-legend">
              <span className="legend-dot legend-dot--total" /> Total
              <span className="legend-dot legend-dot--completed" style={{ marginLeft: 16 }} /> Completed
            </div>
          </div>

          <div className="panel" style={{ alignContent: "start" }}>
            <div className="panel-header">
              <h2>Completion Rate</h2>
            </div>
            <div style={{ textAlign: "center", padding: "28px 0" }}>
              <strong style={{ fontSize: 52, color: "var(--accent)" }}>{completionRate}%</strong>
              <p style={{ color: "var(--muted)", marginTop: 8 }}>of sent requests were signed</p>
            </div>
            <div className="progress-bar">
              <div className="progress-fill" style={{ width: `${completionRate}%` }} />
            </div>
            <p style={{ color: "var(--muted)", fontSize: 13, marginTop: 8 }}>Based on {metrics.total} documents this period</p>
          </div>
        </div>
      </section>
    </AppShell>
  );
}
