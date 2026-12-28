import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import axios from 'axios';
import { AUTH_EXPIRED_EVENT, TOKEN_STORAGE_KEY } from '../api/client';
import { authApi, profileApi } from '../api/endpoints';
import type { ProfileResponse } from '../types/api';

export interface AuthUser {
  userId: number;
  email: string;
}

interface AuthContextValue {
  user: AuthUser | null;
  profile: ProfileResponse | null;
  isLoading: boolean;
  needsProfile: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (email: string, password: string) => Promise<void>;
  logout: () => void;
  setProfile: (profile: ProfileResponse) => void;
  refreshProfile: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function parseJwtUser(token: string): AuthUser | null {
  try {
    const parts = token.split('.');
    if (parts.length !== 3) return null;
    const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
    const json = decodeURIComponent(
      atob(base64)
        .split('')
        .map((c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
        .join('')
    );
    const payload = JSON.parse(json) as { userId?: number; sub?: string; exp?: number };
    if (!payload.userId || !payload.sub) return null;
    if (payload.exp && payload.exp * 1000 <= Date.now()) return null;
    return { userId: payload.userId, email: payload.sub };
  } catch {
    return null;
  }
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(() => {
    const token = localStorage.getItem(TOKEN_STORAGE_KEY);
    return token ? parseJwtUser(token) : null;
  });
  const [profile, setProfile] = useState<ProfileResponse | null>(null);
  const [needsProfile, setNeedsProfile] = useState(false);
  const [isLoading, setIsLoading] = useState<boolean>(() => Boolean(localStorage.getItem(TOKEN_STORAGE_KEY)));

  const logout = useCallback(() => {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
    setUser(null);
    setProfile(null);
    setNeedsProfile(false);
  }, []);

  const refreshProfile = useCallback(async () => {
    const token = localStorage.getItem(TOKEN_STORAGE_KEY);
    const parsed = token ? parseJwtUser(token) : null;
    if (!parsed) {
      logout();
      setIsLoading(false);
      return;
    }
    setUser(parsed);
    try {
      const me = await profileApi.getMe();
      setProfile(me);
      setNeedsProfile(false);
    } catch (err) {
      if (axios.isAxiosError(err) && err.response?.status === 404) {
        setProfile(null);
        setNeedsProfile(true);
      }
    } finally {
      setIsLoading(false);
    }
  }, [logout]);

  useEffect(() => {
    if (user) {
      void refreshProfile();
    } else {
      localStorage.removeItem(TOKEN_STORAGE_KEY);
      setIsLoading(false);
    }
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => {
    const onExpired = () => logout();
    window.addEventListener(AUTH_EXPIRED_EVENT, onExpired);
    return () => window.removeEventListener(AUTH_EXPIRED_EVENT, onExpired);
  }, [logout]);

  const applyToken = async (accessToken: string) => {
    localStorage.setItem(TOKEN_STORAGE_KEY, accessToken);
    setIsLoading(true);
    await refreshProfile();
  };

  const login = async (email: string, password: string) => {
    const { accessToken } = await authApi.login(email, password);
    await applyToken(accessToken);
  };

  const register = async (email: string, password: string) => {
    const { accessToken } = await authApi.register(email, password);
    await applyToken(accessToken);
  };

  const handleSetProfile = (p: ProfileResponse) => {
    setProfile(p);
    setNeedsProfile(false);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        profile,
        isLoading,
        needsProfile,
        login,
        register,
        logout,
        setProfile: handleSetProfile,
        refreshProfile,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
