import { redirect } from "next/navigation";

// /dashboard is an alias for the root dashboard — redirect to keep URLs clean.
export default function DashboardRedirect() {
  redirect("/");
}
