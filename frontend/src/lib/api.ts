import type { ApiResponse, AuthResponse } from '../types/api';

const API_BASE = '/api';

export class ApiError extends Error {
  status: number;
  fieldErrors?: Record<string, string>;

  constructor(message: string, status: number, fieldErrors?: Record<string, string>) {
    super(message);
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

export function getStoredTokens() {
  return {
    accessToken: localStorage.getItem('pt_access_token'),
    refreshToken: localStorage.getItem('pt_refresh_token'),
  };
}

export function storeTokens(accessToken: string, refreshToken: string) {
  localStorage.setItem('pt_access_token', accessToken);
  localStorage.setItem('pt_refresh_token', refreshToken);
}

export function clearTokens() {
  localStorage.removeItem('pt_access_token');
  localStorage.removeItem('pt_refresh_token');
  localStorage.removeItem('pt_user');
}

let refreshPromise: Promise<string | null> | null = null;

async function tryRefreshToken(): Promise<string | null> {
  if (refreshPromise) return refreshPromise;

  const { refreshToken } = getStoredTokens();
  if (!refreshToken) return null;

  refreshPromise = (async () => {
    try {
      const res = await fetch(`${API_BASE}/auth/refresh`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken }),
      });
      if (!res.ok) {
        clearTokens();
        return null;
      }
      const json: ApiResponse<AuthResponse> = await res.json();
      storeTokens(json.data.accessToken, json.data.refreshToken);
      localStorage.setItem('pt_user', JSON.stringify(json.data.user));
      return json.data.accessToken;
    } catch {
      clearTokens();
      return null;
    } finally {
      refreshPromise = null;
    }
  })();

  return refreshPromise;
}

export async function apiFetch<T>(
  path: string,
  options: RequestInit = {},
  retry = true
): Promise<T> {
  const { accessToken } = getStoredTokens();
  const headers = new Headers(options.headers || {});
  if (!(options.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }
  if (accessToken) {
    headers.set('Authorization', `Bearer ${accessToken}`);
  }

  const res = await fetch(`${API_BASE}${path}`, { ...options, headers });

  if (res.status === 401 && retry && !path.startsWith('/auth/')) {
    const newAccess = await tryRefreshToken();
    if (newAccess) {
      return apiFetch<T>(path, options, false);
    }
  }

  const contentType = res.headers.get('content-type') || '';
  if (!contentType.includes('application/json')) {
    if (!res.ok) {
      throw new ApiError(`Request failed (${res.status})`, res.status);
    }
    return undefined as T;
  }

  const json: ApiResponse<T> = await res.json();
  if (!res.ok || !json.success) {
    throw new ApiError(
      json.message || 'Request failed',
      res.status,
      json.meta?.fieldErrors
    );
  }
  return json.data;
}

export async function downloadProtectedFile(path: string, filename: string) {
  const { accessToken } = getStoredTokens();
  const res = await fetch(`${API_BASE}${path}`, {
    headers: accessToken ? { Authorization: `Bearer ${accessToken}` } : {},
  });
  if (!res.ok) {
    throw new ApiError('Failed to download file', res.status);
  }
  const blob = await res.blob();
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}
