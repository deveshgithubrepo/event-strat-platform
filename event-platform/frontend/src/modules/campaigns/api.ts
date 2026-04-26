import { api, unwrap } from "../common/api";
import type { ApiResponse } from "../common/types";

export type Channel = "EMAIL" | "SMS" | "PUSH" | "IN_APP";
export type CampaignStatus = "DRAFT" | "SCHEDULED" | "RUNNING" | "SENT" | "FAILED" | "ARCHIVED";
export type Audience = "ALL" | "ATTENDEES" | "EXHIBITORS" | "SPEAKERS" | "VIPS" | "STAFF" | "CUSTOM";

export interface Campaign {
  id: number; organizationId: number; name: string;
  channel: Channel; status: CampaignStatus; audience: Audience;
  audienceFilter?: Record<string, unknown>;
  subject?: string; body?: string;
  scheduledAt?: string; sentAt?: string;
  sentCount: number; failedCount: number;
  createdBy?: number; createdAt: string;
}

export interface NotificationLog {
  id: number; channel: string; recipient: string; subject?: string;
  status: string; relatedType?: string; relatedId?: string;
  sentAt?: string; createdAt: string;
}

interface PagedResponse<T> { items: T[]; totalElements: number; totalPages: number; }

export const campaignsApi = {
  list: async (): Promise<Campaign[]> => {
    const res = await api.get<ApiResponse<PagedResponse<Campaign>>>("/campaigns?size=100");
    return unwrap(res).items;
  },
  get: async (id: number) => unwrap(await api.get<ApiResponse<Campaign>>(`/campaigns/${id}`)),
  create: async (body: Partial<Campaign>) =>
    unwrap(await api.post<ApiResponse<Campaign>>("/campaigns", body)),
  update: async (id: number, body: Partial<Campaign>) =>
    unwrap(await api.put<ApiResponse<Campaign>>(`/campaigns/${id}`, body)),
  remove: async (id: number) => api.delete(`/campaigns/${id}`),
  send: async (id: number) =>
    unwrap(await api.post<ApiResponse<{ sent: number; failed: number; skipped: number }>>(`/campaigns/${id}/send`, {})),
};

export const notificationsApi = {
  list: async (): Promise<NotificationLog[]> => {
    const res = await api.get<ApiResponse<PagedResponse<NotificationLog>>>("/notifications?size=100");
    return unwrap(res).items;
  },
};
