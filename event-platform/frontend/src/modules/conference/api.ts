import { api, unwrap } from "../common/api";
import type { ApiResponse } from "../common/types";
import type { AbstractStatus, AbstractView, ReviewView, SessionView, Speaker, Track } from "./types";

interface PagedResponse<T> {
  items: T[]; totalElements: number; totalPages: number; page: number; size: number;
  hasNext: boolean; hasPrevious: boolean;
}

export const tracksApi = {
  list: async (): Promise<Track[]> => unwrap(await api.get<ApiResponse<Track[]>>("/tracks")),
  create: async (body: { name: string; slug: string; description?: string; color?: string }) =>
    unwrap(await api.post<ApiResponse<Track>>("/tracks", body)),
  update: async (id: number, body: Partial<Track>) =>
    unwrap(await api.put<ApiResponse<Track>>(`/tracks/${id}`, body)),
  remove: async (id: number) => api.delete(`/tracks/${id}`),
};

export const speakersApi = {
  list: async (): Promise<Speaker[]> => {
    const res = await api.get<ApiResponse<PagedResponse<Speaker>>>("/speakers?size=200");
    return unwrap(res).items;
  },
  create: async (body: Partial<Speaker> & { name: string }) =>
    unwrap(await api.post<ApiResponse<Speaker>>("/speakers", body)),
  update: async (id: number, body: Partial<Speaker>) =>
    unwrap(await api.put<ApiResponse<Speaker>>(`/speakers/${id}`, body)),
  remove: async (id: number) => api.delete(`/speakers/${id}`),
};

export const abstractsApi = {
  list: async (status?: AbstractStatus): Promise<AbstractView[]> => {
    const qs = status ? `&status=${status}` : "";
    const res = await api.get<ApiResponse<PagedResponse<AbstractView>>>(`/abstracts?size=100${qs}`);
    return unwrap(res).items;
  },
  get: async (id: number) => unwrap(await api.get<ApiResponse<AbstractView>>(`/abstracts/${id}`)),
  submit: async (body: { title: string; summary?: string; body: string; trackId?: number }) =>
    unwrap(await api.post<ApiResponse<AbstractView>>("/abstracts", body)),
  decide: async (id: number, body: { status: AbstractStatus; decisionNotes?: string }) =>
    unwrap(await api.post<ApiResponse<AbstractView>>(`/abstracts/${id}/decision`, body)),
};

export const reviewsApi = {
  forAbstract: async (abstractId: number): Promise<ReviewView[]> =>
    unwrap(await api.get<ApiResponse<ReviewView[]>>(`/abstracts/${abstractId}/reviews`)),
  upsert: async (abstractId: number, body: { score?: number; recommendation?: string; comments?: string }) =>
    unwrap(await api.post<ApiResponse<ReviewView>>(`/abstracts/${abstractId}/reviews`, body)),
  mine: async (): Promise<ReviewView[]> =>
    unwrap(await api.get<ApiResponse<ReviewView[]>>(`/reviews/me`)),
  remove: async (id: number) => api.delete(`/reviews/${id}`),
};

export const sessionsApi = {
  schedule: async (): Promise<SessionView[]> =>
    unwrap(await api.get<ApiResponse<SessionView[]>>("/sessions/schedule")),
  list: async (): Promise<SessionView[]> => {
    const res = await api.get<ApiResponse<PagedResponse<SessionView>>>("/sessions?size=200");
    return unwrap(res).items;
  },
  create: async (body: {
    title: string; description?: string; startsAt: string; endsAt: string;
    room?: string; capacity?: number; trackId?: number; abstractId?: number; speakerIds?: number[];
  }) => unwrap(await api.post<ApiResponse<SessionView>>("/sessions", body)),
  update: async (id: number, body: Record<string, unknown>) =>
    unwrap(await api.put<ApiResponse<SessionView>>(`/sessions/${id}`, body)),
  remove: async (id: number) => api.delete(`/sessions/${id}`),
};
