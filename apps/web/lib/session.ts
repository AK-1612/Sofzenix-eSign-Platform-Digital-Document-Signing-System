import type { AuthResponse } from "./api";

const TOKEN_KEY = "sofzenix.accessToken";
const USER_KEY = "sofzenix.user";
/** Short-lived cookie name read by middleware.ts for route protection. */
const SESSION_COOKIE = "sofzenix.session";

export type StoredUser = AuthResponse["user"];

export function getAccessToken(): string | null {
  if (typeof window === "undefined") {
    return null;
  }
  return localStorage.getItem(TOKEN_KEY);
}

export function getStoredUser(): StoredUser | null {
  if (typeof window === "undefined") {
    return null;
  }

  const value = localStorage.getItem(USER_KEY);
  if (!value) {
    return null;
  }

  try {
    return JSON.parse(value) as StoredUser;
  } catch {
    return null;
  }
}

export function storeSession(response: AuthResponse) {
  if (!response.accessToken) {
    return;
  }
  localStorage.setItem(TOKEN_KEY, response.accessToken);
  localStorage.setItem(USER_KEY, JSON.stringify(response.user));
  // Write a non-sensitive presence cookie so the middleware can gate routes.
  // SameSite=Strict prevents CSRF; the JWT itself stays only in localStorage.
  document.cookie = `${SESSION_COOKIE}=1; path=/; SameSite=Strict`;
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
  // Expire the session cookie immediately.
  document.cookie = `${SESSION_COOKIE}=; path=/; expires=Thu, 01 Jan 1970 00:00:00 GMT; SameSite=Strict`;
}
