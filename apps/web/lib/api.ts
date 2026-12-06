const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080/api/v1";

export type DashboardSummary = {
  totalDocuments: number;
  pendingSignatures: number;
  completedDocuments: number;
  expiredRequests: number;
  storageUsage: string;
  recentActivities: string[];
};

export type UserProfile = {
  id: string;
  organizationId: string;
  organizationName: string;
  fullName: string;
  email: string;
  role: string;
  emailVerified?: boolean;
  mobileVerified?: boolean;
  mfaEnabled?: boolean;
};

export type AuthResponse = {
  accessToken: string | null;
  tokenType: "Bearer";
  mfaRequired?: boolean;
  user: UserProfile;
};

export type RegisterPayload = {
  organizationName: string;
  fullName: string;
  email: string;
  mobile?: string;
  password: string;
};

export type LoginPayload = {
  email: string;
  password: string;
  otpCode?: string;
};

export type DocumentSummary = {
  id: string;
  fileName: string;
  contentType: string;
  status: string;
  version: number;
  checksumSha256: string;
  sizeBytes: number;
  uploadedAt: string;
};

export type SigningMode = "SINGLE_SIGNER" | "SEQUENTIAL" | "PARALLEL";

export type RecipientSummary = {
  id: string;
  name: string;
  email: string;
  signingOrder: number;
  status: string;
  signingToken?: string | null;
};

export type SignatureRequestSummary = {
  id: string;
  documentId: string;
  signingMode: SigningMode;
  status: string;
  expiresAt?: string | null;
  createdAt: string;
  recipients: RecipientSummary[];
};

export type CreateSignatureRequestPayload = {
  documentId: string;
  signingMode: SigningMode;
  expiresAt?: string;
  recipients: Array<{
    name: string;
    email: string;
    signingOrder: number;
  }>;
};

export type SigningSessionSummary = {
  requestId: string;
  documentId: string;
  recipientId: string;
  recipientName: string;
  recipientEmail: string;
  recipientStatus: string;
  requestStatus: string;
  comment: string | null;
  expiresAt?: string | null;
};

export type AuditEventSummary = {
  id: string;
  eventType: string;
  resourceType: string;
  resourceId: string;
  eventHash: string;
  previousEventHash: string | null;
  createdAt: string;
};

export type TemplateSummary = {
  id: string;
  name: string;
  description: string | null;
  category: string | null;
  status: "ACTIVE" | "ARCHIVED";
  createdAt: string;
  updatedAt: string;
};

export type CreateTemplatePayload = {
  name: string;
  description?: string;
  category?: string;
};

export type UserSummary = {
  id: string;
  fullName: string;
  email: string;
  mobile: string | null;
  role: string;
  status: string;
  createdAt: string;
};

export async function fetchDashboardSummary(accessToken: string): Promise<DashboardSummary> {
  return apiGet<DashboardSummary>("/dashboard/summary", accessToken);
}

export async function fetchDocuments(accessToken: string, query?: string): Promise<DocumentSummary[]> {
  const qs = query && query.trim() ? `?q=${encodeURIComponent(query.trim())}` : "";
  return apiGet<DocumentSummary[]>(`/documents${qs}`, accessToken);
}

export async function fetchSignatureRequests(accessToken: string): Promise<SignatureRequestSummary[]> {
  return apiGet<SignatureRequestSummary[]>("/signature-requests", accessToken);
}

export async function createSignatureRequest(
  accessToken: string,
  payload: CreateSignatureRequestPayload
): Promise<SignatureRequestSummary> {
  return apiPost<SignatureRequestSummary>("/signature-requests", payload, accessToken);
}

export async function fetchSigningSession(token: string): Promise<SigningSessionSummary> {
  return apiGetPublic<SigningSessionSummary>(`/signing-sessions/${token}`);
}

export type CompleteSigningPayload = {
  signatureType?: string;
  signatureData?: string;
  initials?: string;
  comment?: string;
};

export async function completeSigningSession(token: string, payload?: CompleteSigningPayload): Promise<SigningSessionSummary> {
  return apiPostPublic<SigningSessionSummary>(`/signing-sessions/${token}/complete`, payload);
}

export async function rejectSigningSession(token: string, comment?: string): Promise<SigningSessionSummary> {
  return apiPostPublic<SigningSessionSummary>(`/signing-sessions/${token}/reject`, { comment });
}

export async function approveSigningSession(token: string, comment?: string): Promise<SigningSessionSummary> {
  return apiPostPublic<SigningSessionSummary>(`/signing-sessions/${token}/approve`, { comment });
}


// ── Audit ────────────────────────────────────────────────────────────────────

export async function fetchDocumentAuditTrail(accessToken: string, documentId: string): Promise<AuditEventSummary[]> {
  return apiGet<AuditEventSummary[]>(`/audit/documents/${documentId}`, accessToken);
}

// ── Templates ────────────────────────────────────────────────────────────────

export async function fetchTemplates(accessToken: string): Promise<TemplateSummary[]> {
  return apiGet<TemplateSummary[]>("/templates", accessToken);
}

export async function createTemplate(accessToken: string, payload: CreateTemplatePayload): Promise<TemplateSummary> {
  return apiPost<TemplateSummary>("/templates", payload, accessToken);
}

export async function updateTemplate(accessToken: string, id: string, payload: CreateTemplatePayload): Promise<TemplateSummary> {
  return apiPut<TemplateSummary>(`/templates/${id}`, payload, accessToken);
}

export async function archiveTemplate(accessToken: string, id: string): Promise<void> {
  await apiDelete(`/templates/${id}`, accessToken);
}

// ── Admin ─────────────────────────────────────────────────────────────────────

export type CreateAdminUserPayload = {
  fullName: string;
  email: string;
  mobile?: string;
  password: string;
  role: string;
};

export async function fetchAdminUsers(accessToken: string): Promise<UserSummary[]> {
  return apiGet<UserSummary[]>("/admin/users", accessToken);
}

export async function createAdminUser(accessToken: string, payload: CreateAdminUserPayload): Promise<UserSummary> {
  return apiPost<UserSummary>("/admin/users", payload, accessToken);
}

export async function updateAdminUserRole(accessToken: string, userId: string, role: string): Promise<UserSummary> {
  return apiPatch<UserSummary>(`/admin/users/${userId}/role`, { role }, accessToken);
}

export async function updateAdminUserStatus(accessToken: string, userId: string, status: string): Promise<UserSummary> {
  return apiPatch<UserSummary>(`/admin/users/${userId}/status`, { status }, accessToken);
}

// ── Notifications ─────────────────────────────────────────────────────────────

export async function sendSigningReminder(
  accessToken: string,
  requestId: string,
  recipientEmail: string
): Promise<{ success: boolean; message: string; signingLink?: string }> {
  return apiPost("/notifications/send-reminder", { requestId, recipientEmail }, accessToken);
}

// ── API Keys & Webhooks ───────────────────────────────────────────────────────

export type ApiKeySummary = {
  id: string;
  name: string;
  keyPrefix: string;
  fullKey?: string;
  createdAt: string;
  active: boolean;
};

export type WebhookSummary = {
  id: string;
  targetUrl: string;
  events: string[];
  secretKey: string;
  active: boolean;
};

export async function fetchApiKeys(accessToken: string): Promise<ApiKeySummary[]> {
  return apiGet<ApiKeySummary[]>("/admin/api-keys", accessToken);
}

export async function createApiKey(accessToken: string, name: string): Promise<ApiKeySummary> {
  return apiPost<ApiKeySummary>("/admin/api-keys", { name }, accessToken);
}

export async function revokeApiKey(accessToken: string, id: string): Promise<void> {
  await apiDelete(`/admin/api-keys/${id}`, accessToken);
}

export async function fetchWebhooks(accessToken: string): Promise<WebhookSummary[]> {
  return apiGet<WebhookSummary[]>("/admin/webhooks", accessToken);
}

export async function createWebhook(
  accessToken: string,
  targetUrl: string,
  events: string[]
): Promise<WebhookSummary> {
  return apiPost<WebhookSummary>("/admin/webhooks", { targetUrl, events }, accessToken);
}

export async function deleteWebhook(accessToken: string, id: string): Promise<void> {
  await apiDelete(`/admin/webhooks/${id}`, accessToken);
}

// ── Billing ───────────────────────────────────────────────────────────────────

export type BillingInvoice = {
  invoiceNumber: string;
  date: string;
  amount: string;
  status: string;
};

export type SubscriptionSummary = {
  planId: string;
  planName: string;
  status: string;
  documentsUsed: number;
  documentQuota: number;
  renewsAt: string;
  invoices: BillingInvoice[];
};

export type CheckoutResponse = {
  success: boolean;
  message: string;
  checkoutUrl?: string | null;
  subscription?: SubscriptionSummary;
};

export async function fetchMySubscription(accessToken: string): Promise<SubscriptionSummary> {
  return apiGet<SubscriptionSummary>("/billing/my-plan", accessToken);
}

export async function checkoutPlan(accessToken: string, planId: string): Promise<CheckoutResponse> {
  return apiPost<CheckoutResponse>("/billing/checkout", { planId, paymentGateway: "INTERNAL" }, accessToken);
}

// ── Reports ───────────────────────────────────────────────────────────────────

export type MonthlyMetric = {
  month: string;
  total: number;
  completed: number;
};

export type ReportSummary = {
  totalDocuments: number;
  completedSignatures: number;
  pendingSignatures: number;
  rejectedRequests: number;
  completionRatePercent: number;
  monthlyMetrics: MonthlyMetric[];
};

export async function fetchReportSummary(accessToken: string): Promise<ReportSummary> {
  return apiGet<ReportSummary>("/reports/summary", accessToken);
}

export async function exportReportCsv(accessToken: string): Promise<Blob> {
  const response = await fetch(`${API_BASE_URL}/reports/export`, {
    headers: { Authorization: `Bearer ${accessToken}` }
  });
  if (!response.ok) throw new Error(`Export failed: ${response.status}`);
  return response.blob();
}

export async function downloadDocumentContent(accessToken: string, id: string): Promise<Blob> {
  const response = await fetch(`${API_BASE_URL}/documents/${id}/content`, {
    headers: { Authorization: `Bearer ${accessToken}` }
  });
  if (!response.ok) throw new Error(`Download failed: ${response.status}`);
  return response.blob();
}

export async function register(payload: RegisterPayload): Promise<AuthResponse> {
  return apiPost<AuthResponse>("/auth/register", payload);
}

export async function login(payload: LoginPayload): Promise<AuthResponse> {
  // ── DEV MOCK ── bypasses the backend so the UI can be explored without a
  // running API. Remove this block (and the early return) once the backend is up.
  if (payload.email === "demo@sofzenix.dev" && payload.password === "demo1234") {
    return {
      accessToken: "mock-jwt-token-for-local-ui-exploration",
      tokenType: "Bearer",
      user: {
        id: "00000000-0000-0000-0000-000000000001",
        organizationId: "00000000-0000-0000-0000-000000000002",
        organizationName: "Sofzenix Demo Org",
        fullName: "Demo Admin",
        email: payload.email,
        role: "ADMIN"
      }
    };
  }
  // ── END DEV MOCK ──

  return apiPost<AuthResponse>("/auth/login", payload);
}

export async function uploadDocument(accessToken: string, file: File): Promise<DocumentSummary> {
  const body = new FormData();
  body.append("file", file);
  const response = await fetch(`${API_BASE_URL}/documents`, {
    method: "POST",
    headers: { Authorization: `Bearer ${accessToken}` },
    body
  });
  if (!response.ok) throw new Error(`Document upload failed: ${response.status}`);
  return response.json() as Promise<DocumentSummary>;
}

export async function archiveDocument(accessToken: string, id: string): Promise<void> {
  await apiDelete(`/documents/${id}/archive`, accessToken, "PUT");
}

export async function deleteDocument(accessToken: string, id: string): Promise<void> {
  await apiDelete(`/documents/${id}`, accessToken);
}

async function apiGet<T>(path: string, accessToken: string): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    headers: {
      Authorization: `Bearer ${accessToken}`
    },
    cache: "no-store"
  });

  if (!response.ok) {
    throw new Error(`API request failed: ${response.status}`);
  }

  return response.json() as Promise<T>;
}

async function apiPost<T>(path: string, payload: unknown, accessToken?: string): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      ...(accessToken ? { Authorization: `Bearer ${accessToken}` } : {})
    },
    body: JSON.stringify(payload)
  });

  if (!response.ok) {
    throw new Error(`API request failed: ${response.status}`);
  }

  return response.json() as Promise<T>;
}

async function apiGetPublic<T>(path: string): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    cache: "no-store"
  });

  if (!response.ok) {
    throw new Error(`API request failed: ${response.status}`);
  }

  return response.json() as Promise<T>;
}

async function apiPostPublic<T>(path: string, payload?: unknown): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method: "POST",
    headers: payload ? { "Content-Type": "application/json" } : {},
    body: payload ? JSON.stringify(payload) : undefined
  });


  if (!response.ok) {
    throw new Error(`API request failed: ${response.status}`);
  }

  return response.json() as Promise<T>;
}

async function apiPut<T>(path: string, payload: unknown, accessToken: string): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method: "PUT",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${accessToken}`
    },
    body: JSON.stringify(payload)
  });

  if (!response.ok) {
    throw new Error(`API request failed: ${response.status}`);
  }

  return response.json() as Promise<T>;
}

async function apiPatch<T>(path: string, payload: unknown, accessToken: string): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method: "PATCH",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${accessToken}`
    },
    body: JSON.stringify(payload)
  });

  if (!response.ok) {
    throw new Error(`API request failed: ${response.status}`);
  }

  return response.json() as Promise<T>;
}

async function apiDelete(path: string, accessToken: string, method: "DELETE" | "PUT" = "DELETE"): Promise<void> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method,
    headers: { Authorization: `Bearer ${accessToken}` }
  });
  if (!response.ok) throw new Error(`API request failed: ${response.status}`);
}

// ── Auth Security (OTP, MFA, Password Reset, Logout) ─────────────────────────

export type ChallengeResponse = {
  message: string;
  channel: string;
  devCode: string | null;
};

export async function logoutSession(accessToken: string): Promise<void> {
  await fetch(`${API_BASE_URL}/auth/logout`, {
    method: "POST",
    headers: { Authorization: `Bearer ${accessToken}` }
  }).catch(() => {});
}

export async function fetchProfile(accessToken: string): Promise<UserProfile> {
  return apiGet<UserProfile>("/auth/me", accessToken);
}

export async function sendOtp(accessToken: string, channel: "EMAIL" | "MOBILE"): Promise<ChallengeResponse> {
  return apiPost<ChallengeResponse>("/auth/otp/send", { channel }, accessToken);
}

export async function verifyOtp(accessToken: string, otpCode: string, channel: "EMAIL" | "MOBILE"): Promise<UserProfile> {
  return apiPost<UserProfile>("/auth/otp/verify", { otpCode, channel }, accessToken);
}

export async function forgotPassword(email: string): Promise<ChallengeResponse> {
  return apiPostPublic<ChallengeResponse>("/auth/forgot-password", { email });
}

export async function resetPassword(email: string, token: string, newPassword: string): Promise<void> {
  const response = await fetch(`${API_BASE_URL}/auth/reset-password`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email, token, newPassword })
  });
  if (!response.ok) throw new Error(`API request failed: ${response.status}`);
}

export async function toggleMfa(accessToken: string, enabled: boolean): Promise<UserProfile> {
  return apiPost<UserProfile>("/auth/mfa/toggle", { enabled }, accessToken);
}

// ── Document Versions ────────────────────────────────────────────────────────

export type DocumentVersionSummary = {
  id: string;
  versionNumber: number;
  checksumSha256: string;
  sizeBytes: number;
  uploadedByName: string;
  createdAt: string;
};

export async function fetchDocumentVersions(accessToken: string, documentId: string): Promise<DocumentVersionSummary[]> {
  return apiGet<DocumentVersionSummary[]>(`/documents/${documentId}/versions`, accessToken);
}

export async function uploadDocumentVersion(accessToken: string, documentId: string, file: File): Promise<DocumentSummary> {
  const body = new FormData();
  body.append("file", file);
  const response = await fetch(`${API_BASE_URL}/documents/${documentId}/versions`, {
    method: "POST",
    headers: { Authorization: `Bearer ${accessToken}` },
    body
  });
  if (!response.ok) throw new Error(`Version upload failed: ${response.status}`);
  return response.json() as Promise<DocumentSummary>;
}

// ── Admin Overview, Monitoring, Banners, OAuth ───────────────────────────────

export type AdminOverview = {
  organizationId: string;
  organizationName: string;
  organizationStatus: string;
  totalUsers: number;
  totalDocuments: number;
  storageBytes: number;
  activeApiKeys: number;
  activeWebhooks: number;
  totalAuditEvents: number;
};

export type AuditLogEntry = {
  id: string;
  eventType: string;
  resourceType: string;
  resourceId: string;
  ipAddress: string | null;
  createdAt: string;
};

export type BannerSummary = {
  id: string;
  title: string;
  message: string;
  active: boolean;
  createdAt: string;
};

export async function fetchActiveBanners(accessToken: string): Promise<BannerSummary[]> {
  return apiGet<BannerSummary[]>("/banners/active", accessToken);
}

export async function fetchAdminOverview(accessToken: string): Promise<AdminOverview> {
  return apiGet<AdminOverview>("/admin/overview", accessToken);
}

export async function fetchAdminDocuments(accessToken: string): Promise<DocumentSummary[]> {
  return apiGet<DocumentSummary[]>("/admin/documents", accessToken);
}

export async function fetchAdminAuditLogs(accessToken: string): Promise<AuditLogEntry[]> {
  return apiGet<AuditLogEntry[]>("/admin/audit-logs", accessToken);
}

export async function fetchAdminBanners(accessToken: string): Promise<BannerSummary[]> {
  return apiGet<BannerSummary[]>("/admin/banners", accessToken);
}

export async function createAdminBanner(accessToken: string, title: string, message: string): Promise<BannerSummary> {
  return apiPost<BannerSummary>("/admin/banners", { title, message }, accessToken);
}

export async function deactivateAdminBanner(accessToken: string, id: string): Promise<void> {
  await apiDelete(`/admin/banners/${id}`, accessToken);
}

export async function exchangeOAuthToken(clientId: string, clientSecret: string): Promise<{
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  scope: string;
}> {
  return apiPostPublic("/oauth/token", {
    grantType: "client_credentials",
    clientId,
    clientSecret
  });
}
