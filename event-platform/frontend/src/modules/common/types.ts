export type Role = "ADMIN" | "ORGANIZER" | "ATTENDEE" | "EXHIBITOR" | "STAFF" | "VIP";

export interface User {
  id: number;
  email: string;
  firstName?: string;
  lastName?: string;
  phone?: string;
  avatarUrl?: string;
  bio?: string;
  enabled: boolean;
  emailVerified: boolean;
  organizationId?: number;
  organizationName?: string;
  roles: Role[];
  lastLoginAt?: string;
  createdAt: string;
}

export interface AuthTokens {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: User;
}

export interface ApiResponse<T> {
  success: boolean;
  message?: string;
  data?: T;
  error?: { code: string; message: string };
  timestamp: string;
}
