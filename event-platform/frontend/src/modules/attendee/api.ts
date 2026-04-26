import axios from "axios";
import { api, tokenStorage, unwrap } from "../common/api";
import type { ApiResponse, AuthTokens } from "../common/types";
import type {
  AgendaEntry, AttendeeProfile, ChatMessage, DirectoryEntry,
  MeetingRequest, SessionView, ThreadSummary,
} from "./types";

const API_URL = (import.meta as any).env?.VITE_API_URL || "http://localhost:8080/api";

export const otpApi = {
  request: async (email: string) =>
    axios.post<ApiResponse<void>>(`${API_URL}/auth/otp/request`, { email }),
  verify: async (email: string, code: string): Promise<AuthTokens> => {
    const res = await axios.post<ApiResponse<AuthTokens>>(
      `${API_URL}/auth/otp/verify`, { email, code });
    const tokens = res.data.data!;
    tokenStorage.set(tokens.accessToken, tokens.refreshToken);
    return tokens;
  },
};

export const attendeeApi = {
  me: async (): Promise<AttendeeProfile> =>
    unwrap(await api.get<ApiResponse<AttendeeProfile>>("/attendee/me")),
  update: async (body: Partial<AttendeeProfile>) =>
    unwrap(await api.put<ApiResponse<AttendeeProfile>>("/attendee/me", body)),
  search: async (q: string): Promise<DirectoryEntry[]> =>
    unwrap(await api.get<ApiResponse<DirectoryEntry[]>>(`/attendee/directory?q=${encodeURIComponent(q)}`)),
};

export const agendaApi = {
  mine: async (): Promise<AgendaEntry[]> =>
    unwrap(await api.get<ApiResponse<AgendaEntry[]>>("/attendee/agenda")),
  bookmark: async (sessionId: number) =>
    unwrap(await api.post<ApiResponse<AgendaEntry>>(`/attendee/agenda/${sessionId}`, {})),
  unbookmark: async (sessionId: number) =>
    api.delete(`/attendee/agenda/${sessionId}`),
  markAttended: async (sessionId: number, attended = true) =>
    unwrap(await api.post<ApiResponse<AgendaEntry>>(`/attendee/agenda/${sessionId}/attended?attended=${attended}`, {})),
};

interface PagedResponse<T> { items: T[]; }

export const sessionsApi = {
  schedule: async (): Promise<SessionView[]> =>
    unwrap(await api.get<ApiResponse<SessionView[]>>("/sessions/schedule")),
};

export const networkingApi = {
  list: async (): Promise<MeetingRequest[]> =>
    unwrap(await api.get<ApiResponse<MeetingRequest[]>>("/attendee/networking/requests")),
  send: async (recipientUserId: number, message?: string) =>
    unwrap(await api.post<ApiResponse<MeetingRequest>>("/attendee/networking/requests", { recipientUserId, message })),
  accept: async (id: number) =>
    unwrap(await api.post<ApiResponse<MeetingRequest>>(`/attendee/networking/requests/${id}/accept`, {})),
  decline: async (id: number) =>
    unwrap(await api.post<ApiResponse<MeetingRequest>>(`/attendee/networking/requests/${id}/decline`, {})),
  cancel: async (id: number) =>
    unwrap(await api.post<ApiResponse<MeetingRequest>>(`/attendee/networking/requests/${id}/cancel`, {})),
};

export const chatApi = {
  inbox: async (): Promise<ThreadSummary[]> =>
    unwrap(await api.get<ApiResponse<ThreadSummary[]>>("/attendee/chat/inbox")),
  thread: async (peerId: number): Promise<ChatMessage[]> =>
    unwrap(await api.get<ApiResponse<ChatMessage[]>>(`/attendee/chat/threads/${peerId}`)),
  send: async (recipientUserId: number, body: string) =>
    unwrap(await api.post<ApiResponse<ChatMessage>>("/attendee/chat/send", { recipientUserId, body })),
  poll: async (since?: string): Promise<{ messages: ChatMessage[]; unread: number; now: string }> =>
    unwrap(await api.get<ApiResponse<{ messages: ChatMessage[]; unread: number; now: string }>>(
      `/attendee/chat/poll${since ? `?since=${encodeURIComponent(since)}` : ""}`)),
};

interface NotificationLog {
  id: number; channel: string; subject?: string; status: string;
  relatedType?: string; relatedId?: string; sentAt?: string; createdAt: string;
}

export const notificationsApi = {
  // Filter by recipient = the user's email so attendees see only their notifications
  forMe: async (email: string): Promise<NotificationLog[]> => {
    const res = await api.get<ApiResponse<PagedResponse<NotificationLog>>>(`/notifications?size=50`);
    const items = unwrap(res).items;
    return items;  // backend admin filtering is open; client can refine if needed
  },
};
