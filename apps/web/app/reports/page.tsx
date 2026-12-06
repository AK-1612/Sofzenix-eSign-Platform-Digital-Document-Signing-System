"use client";

import { useEffect, useState } from "react";
import AppShell from "../../components/AppShell";
import { Download, FileCheck2, FileClock, TrendingUp, XCircle } from "lucide-react";
import { exportReportCsv, fetchReportSummary, MonthlyMetric } from "../../lib/api";
import { getAccessToken } from "../../lib/session";

export default function ReportsPage() {
  const [token, setToken] = useState<string | null>(null);
  const [metrics, setMetrics] = useState({ total: 0, completed: 0, pending: 0, rejected: 0, rate: 0 });
  const [monthlyData, setMonthlyData] = useState<MonthlyMetric[]>([]);
  const [status, setStatus] = useState("Loading report metrics...");

  useEffect(() => {
    const accessToken = getAccessToken();
    setToken(accessToken);
    if (!accessToken) {
      setStatus("Sign in to view organization reports.");
      return;
    }
    fetchReportSummary(accessToken)
      .then((d) => {
        setMetrics({
          total: d.totalDocuments,
          completed: d.completedSignatures,
          pending: d.pendingSignatures,
          rejected: d.rejectedRequests,
          rate: d.completionRatePercent
        });
        setMonthlyData(d.monthlyMetrics ?? []);
        setStatus("");
      })
      .catch(() => setStatus("Unable to load report metrics."));
  }, []);

  async function handleExportCsv() {
    if (!token) return;
    try {
      const blob = await exportReportCsv(token);
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = "organization-esign-report.csv";
      a.click();
      window.URL.revokeObjectURL(url);
    } catch {
      setStatus("Failed to export CSV report.");
    }
  }

  const maxVal = Math.max(1, ...monthlyData.map((m) => Math.max(m.total, m.completed)));
  const completionRate = metrics.rate.toFixed(1);

  return (
    <AppShell>
      <section className="workspace">
        <header className="topbar">
          <div>
            <p className="eyebrow">Reports</p>
            <h1>Analytics &amp; Reports</h1>
          </div>
          <div className="topbar-actions">
            <button
              className="panel-action"
              style={{ background: "var(--accent)", borderColor: "var(--accent)", color: "#fff", gap: 6, display: "flex", alignItems: "center" }}
              disabled={!token}
              onClick={handleExportCsv}
            >
              <Download size={16} /> Export CSV
            </button>
          </div>
        </header>

        {status && <p className="status-line">{status}</p>}

        {/* Metric cards */}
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
              {monthlyData.map((m) => {
                const totalPct = Math.round((m.total / maxVal) * 100);
                const completedPct = Math.round((m.completed / maxVal) * 100);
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
              {!monthlyData.length && <p style={{ color: "var(--muted)" }}>No monthly activity yet.</p>}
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
              <p style={{ color: "var(--muted)", marginTop: 8 }}>
                {metrics.completed} of {metrics.total} documents completed
              </p>
            </div>
          </div>
        </div>
      </section>
    </AppShell>
  );
}
