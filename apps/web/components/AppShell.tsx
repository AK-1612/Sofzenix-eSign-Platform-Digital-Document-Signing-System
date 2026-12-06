"use client";

import { usePathname } from "next/navigation";
import {
  Activity,
  BarChart3,
  CreditCard,
  FileCheck2,
  FileSignature,
  FileClock,
  KeyRound,
  LayoutDashboard,
  ShieldCheck,
  UsersRound
} from "lucide-react";

const NAV_LINKS = [
  { href: "/", label: "Dashboard", icon: LayoutDashboard },
  { href: "/documents", label: "Documents", icon: FileCheck2 },
  { href: "/signatures", label: "Signatures", icon: FileSignature },
  { href: "/audit", label: "Audit Trail", icon: Activity },
  { href: "/templates", label: "Templates", icon: FileClock },
  { href: "/reports", label: "Reports", icon: BarChart3 },
  { href: "/billing", label: "Billing", icon: CreditCard },
  { href: "/api-keys", label: "Developer API", icon: KeyRound },
  { href: "/security", label: "Security & MFA", icon: ShieldCheck },
  { href: "/admin", label: "Admin", icon: UsersRound }
];


export default function AppShell({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();

  return (
    <main className="app-shell">
      <aside className="sidebar" aria-label="Primary navigation">
        <div className="brand">
          <div className="brand-mark">S</div>
          <div>
            <strong>Sofzenix</strong>
            <span>eSign Platform</span>
          </div>
        </div>
        <nav>
          {NAV_LINKS.map(({ href, label, icon: Icon }) => (
            <a
              key={href}
              href={href}
              className={pathname === href ? "active" : undefined}
              aria-current={pathname === href ? "page" : undefined}
            >
              <Icon size={18} />
              {label}
            </a>
          ))}
        </nav>
      </aside>
      {children}
    </main>
  );
}
