import { api, unwrap } from "../common/api";
import type { ApiResponse } from "../common/types";

export type ZoneType = "GENERAL" | "VIP" | "PRESS" | "STAFF" | "EXHIBITOR" | "RESTRICTED";
export type SeatStatus = "AVAILABLE" | "HELD" | "ASSIGNED" | "CHECKED_IN" | "BLOCKED";
export type Tier = "PLATINUM" | "GOLD" | "SILVER";

export interface Zone {
  id: number; name: string; type: ZoneType; capacity: number; color: string;
  description?: string; assignedSeats: number; availableSeats: number;
}
export interface Seat {
  id: number; zoneId: number; zoneName: string; code: string;
  rowLabel?: string; seatNumber?: string; status: SeatStatus;
  assignedUserId?: number | null; assigneeName?: string | null; assigneeEmail?: string | null;
  assignedAt?: string; checkedInAt?: string; notes?: string;
}
export interface Vip {
  id: number; userId: number; userName: string; userEmail: string;
  tier: Tier; hostName?: string; hostEmail?: string;
  specialRequests?: string; dietary?: string; notes?: string;
}

export const zonesApi = {
  list: async (): Promise<Zone[]> => unwrap(await api.get<ApiResponse<Zone[]>>("/zones")),
  create: async (body: { name: string; type?: ZoneType; capacity?: number; color?: string; description?: string }) =>
    unwrap(await api.post<ApiResponse<Zone>>("/zones", body)),
  update: async (id: number, body: Partial<Zone>) =>
    unwrap(await api.put<ApiResponse<Zone>>(`/zones/${id}`, body)),
  remove: async (id: number) => api.delete(`/zones/${id}`),
};

export const seatsApi = {
  list: async (zoneId: number): Promise<Seat[]> =>
    unwrap(await api.get<ApiResponse<Seat[]>>(`/zones/${zoneId}/seats`)),
  create: async (zoneId: number, body: { code: string; rowLabel?: string; seatNumber?: string; notes?: string }) =>
    unwrap(await api.post<ApiResponse<Seat>>(`/zones/${zoneId}/seats`, body)),
  assign: async (id: number, userId: number, notes?: string) =>
    unwrap(await api.post<ApiResponse<Seat>>(`/seats/${id}/assign`, { userId, notes })),
  unassign: async (id: number) =>
    unwrap(await api.post<ApiResponse<Seat>>(`/seats/${id}/unassign`, {})),
  checkIn: async (id: number) =>
    unwrap(await api.post<ApiResponse<Seat>>(`/seats/${id}/check-in`, {})),
  block: async (id: number, block: boolean) =>
    unwrap(await api.post<ApiResponse<Seat>>(`/seats/${id}/block?block=${block}`, {})),
};

export const vipsApi = {
  list: async (): Promise<Vip[]> => unwrap(await api.get<ApiResponse<Vip[]>>("/vips")),
  upsert: async (body: { userId: number; tier?: Tier; hostName?: string; hostEmail?: string; specialRequests?: string; dietary?: string; notes?: string }) =>
    unwrap(await api.post<ApiResponse<Vip>>("/vips", body)),
  remove: async (id: number) => api.delete(`/vips/${id}`),
};
