import React, { createContext, useContext, useState } from 'react';
import { apiFetch, clearTokens, storeTokens } from '../lib/api';
import type { AuthResponse, UserSummary } from '../types/api';

interface AuthContextValue {
  user: UserSummary | null;
  isAuthenticated: boolean;
  isAdmin: boolean;
  isStudent: boolean;
  login: (email: string, password: string) => Promise<UserSummary>;
  registerStudent: (payload: Record<string, unknown>) => Promise<UserSummary>;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

function loadStoredUser(): UserSummary | null {
  try {
    const raw = localStorage.getItem('pt_user');
    return raw ? (JSON.parse(raw) as UserSummary) : null;
  } catch {
    return null;
  }
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<UserSummary | null>(() => loadStoredUser());

  const persistSession = (auth: AuthResponse): UserSummary => {
    storeTokens(auth.accessToken, auth.refreshToken);
    localStorage.setItem('pt_user', JSON.stringify(auth.user));
    setUser(auth.user);
    return auth.user;
  };

  const login = async (email: string, password: string): Promise<UserSummary> => {
    const auth = await apiFetch<AuthResponse>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    });
    return persistSession(auth);
  };

  const registerStudent = async (payload: Record<string, unknown>): Promise<UserSummary> => {
    const auth = await apiFetch<AuthResponse>('/auth/register', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
    return persistSession(auth);
  };

  const logout = async () => {
    const refreshToken = localStorage.getItem('pt_refresh_token');
    try {
      await apiFetch('/auth/logout', {
        method: 'POST',
        body: JSON.stringify(refreshToken ? { refreshToken } : {}),
      });
    } catch {
      // ignore errors during logout cleanup
    } finally {
      clearTokens();
      setUser(null);
    }
  };

  const isAdmin = user?.role === 'ROLE_ADMIN' || user?.role === 'ROLE_SUPER_ADMIN';
  const isStudent = user?.role === 'ROLE_STUDENT';

  return (
    <AuthContext.Provider
      value={{
        user,
        isAuthenticated: !!user,
        isAdmin,
        isStudent,
        login,
        registerStudent,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return ctx;
}
