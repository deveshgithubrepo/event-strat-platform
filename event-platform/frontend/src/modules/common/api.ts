import axios, { AxiosError, AxiosInstance, InternalAxiosRequestConfig } from "axios";
import type { ApiResponse, AuthTokens } from "./types";

const API_URL = import.meta.env.VITE_API_URL || "http://localhost:8080/api";

const ACCESS_KEY = "ep_access_token";
const REFRESH_KEY = "ep_refresh_token";

export const tokenStorage = {
  getAccess: () => localStorage.getItem(ACCESS_KEY),
  getRefresh: () => localStorage.getItem(REFRESH_KEY),
  set: (access: string, refresh: string) => {
    localStorage.setItem(ACCESS_KEY, access);
    localStorage.setItem(REFRESH_KEY, refresh);
  },
  clear: () => {
    localStorage.removeItem(ACCESS_KEY);
    localStorage.removeItem(REFRESH_KEY);
  },
};

export const api: AxiosInstance = axios.create({
  baseURL: API_URL,
  headers: { "Content-Type": "application/json" },
});

api.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = tokenStorage.getAccess();
  if (token && config.headers) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

let refreshing: Promise<string | null> | null = null;

async function performRefresh(): Promise<string | null> {
  const refreshToken = tokenStorage.getRefresh();
  if (!refreshToken) return null;
  try {
    const res = await axios.post<ApiResponse<AuthTokens>>(`${API_URL}/auth/refresh`, { refreshToken });
    const data = res.data.data;
    if (!data) return null;
    tokenStorage.set(data.accessToken, data.refreshToken);
    return data.accessToken;
  } catch {
    tokenStorage.clear();
    return null;
  }
}

api.interceptors.response.use(
  (res) => res,
  async (err: AxiosError) => {
    const original = err.config as InternalAxiosRequestConfig & { _retry?: boolean };
    if (err.response?.status === 401 && !original._retry && !original.url?.includes("/auth/")) {
      original._retry = true;
      refreshing = refreshing ?? performRefresh();
      const newToken = await refreshing;
      refreshing = null;
      if (newToken && original.headers) {
        original.headers.Authorization = `Bearer ${newToken}`;
        return api(original);
      }
    }
    return Promise.reject(err);
  }
);

export function unwrap<T>(res: { data: ApiResponse<T> }): T {
  if (!res.data.success || res.data.data === undefined || res.data.data === null) {
    throw new Error(res.data.error?.message || res.data.message || "Request failed");
  }
  return res.data.data;
}

export function errorMessage(err: unknown): string {
  if (axios.isAxiosError(err)) {
    const apiErr = err.response?.data as ApiResponse<unknown> | undefined;
    return apiErr?.error?.message || apiErr?.message || err.message;
  }
  if (err instanceof Error) return err.message;
  return "Unknown error";
}
