import { createContext, useCallback, useContext, useEffect, useMemo, useState, ReactNode } from "react";
import { api, tokenStorage, unwrap } from "../common/api";
import type { ApiResponse, AuthTokens, Role, User } from "../common/types";

interface AuthState {
  user: User | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<void>;
  signup: (data: SignupData) => Promise<void>;
  logout: () => Promise<void>;
  hasRole: (role: Role) => boolean;
}

export interface SignupData {
  email: string;
  password: string;
  firstName?: string;
  lastName?: string;
  organizationSlug?: string;
  roles?: Role[];
}

const AuthContext = createContext<AuthState | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);

  const refreshMe = useCallback(async () => {
    if (!tokenStorage.getAccess()) {
      setUser(null);
      setLoading(false);
      return;
    }
    try {
      const res = await api.get<ApiResponse<User>>("/auth/me");
      setUser(unwrap(res));
    } catch {
      tokenStorage.clear();
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    refreshMe();
  }, [refreshMe]);

  const login = useCallback(async (email: string, password: string) => {
    const res = await api.post<ApiResponse<AuthTokens>>("/auth/login", { email, password });
    const tokens = unwrap(res);
    tokenStorage.set(tokens.accessToken, tokens.refreshToken);
    setUser(tokens.user);
  }, []);

  const signup = useCallback(async (data: SignupData) => {
    const res = await api.post<ApiResponse<AuthTokens>>("/auth/signup", data);
    const tokens = unwrap(res);
    tokenStorage.set(tokens.accessToken, tokens.refreshToken);
    setUser(tokens.user);
  }, []);

  const logout = useCallback(async () => {
    const refreshToken = tokenStorage.getRefresh();
    try {
      if (refreshToken) {
        await api.post("/auth/logout", { refreshToken });
      }
    } catch {
      // ignore — clear local state regardless
    }
    tokenStorage.clear();
    setUser(null);
  }, []);

  const hasRole = useCallback((role: Role) => user?.roles.includes(role) ?? false, [user]);

  const value = useMemo<AuthState>(
    () => ({ user, loading, login, signup, logout, hasRole }),
    [user, loading, login, signup, logout, hasRole]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useAuth must be used within an AuthProvider");
  return ctx;
}
