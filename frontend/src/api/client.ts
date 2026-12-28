import axios, { AxiosError } from 'axios';

export const TOKEN_STORAGE_KEY = 'pulse_access_token';
export const AUTH_EXPIRED_EVENT = 'pulse:auth-expired';

const baseURL = (import.meta.env.VITE_API_BASE_URL as string | undefined)?.replace(/\/+$/, '')
  || 'http://localhost:8080';

export const apiClient = axios.create({
  baseURL,
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_STORAGE_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError) => {
    const status = error.response?.status;
    const url = error.config?.url ?? '';
    const isAuthEndpoint = url.includes('/api/auth/login') || url.includes('/api/auth/register');

    if (status === 401 && !isAuthEndpoint) {
      localStorage.removeItem(TOKEN_STORAGE_KEY);
      window.dispatchEvent(new Event(AUTH_EXPIRED_EVENT));
    }
    return Promise.reject(error);
  }
);

export function getErrorMessage(error: unknown, fallback = 'Something went wrong'): string {
  if (axios.isAxiosError(error)) {
    const data = error.response?.data as { error?: string; message?: string; fields?: Record<string, string> } | undefined;
    if (data?.fields) {
      const first = Object.values(data.fields)[0];
      if (first) return first;
    }
    if (data?.error) return data.error;
    if (data?.message) return data.message;
    if (error.response?.status === 429) return 'Rate limit exceeded. Please wait a moment.';
    if (error.message) return error.message;
  }
  if (error instanceof Error) return error.message;
  return fallback;
}
