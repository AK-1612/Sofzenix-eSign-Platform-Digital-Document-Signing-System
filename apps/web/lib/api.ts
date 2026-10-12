const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080/api/v1";

export type DashboardSummary = {
  totalDocuments: number;
  pendingSignatures: number;
  completedDocuments: number;
  expiredRequests: number;
  storageUsage: string;
  recentActivities: string[];
};

export type AuthResponse = {
  accessToken: string;
  tokenType: "Bearer";
  user: {
    id: string;
    organizationId: string;
    organizationName: string;
    fullName: string;
    email: string;
    role: string;
  };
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

export async function fetchDocuments(accessToken: string): Promise<DocumentSummary[]> {
  return apiGet<DocumentSummary[]>("/documents", accessToken);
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

export async function fetchAdminUsers(accessToken: string): Promise<UserSummary[]> {
  return apiGet<UserSummary[]>("/admin/users", accessToken);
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

async function apiDelete(path: string, accessToken: string, method: "DELETE" | "PUT" = "DELETE"): Promise<void> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method,
    headers: { Authorization: `Bearer ${accessToken}` }
  });
  if (!response.ok) throw new Error(`API request failed: ${response.status}`);
}
