import { api, unwrap } from "../common/api";
import type { ApiResponse } from "../common/types";

export interface RevenueSummary {
  capturedCents: number; pendingCents: number; refundedCents: number;
  currency: string; capturedCount: number; pendingCount: number;
}

export interface Overview {
  totalUsers: number; totalAttendees: number; totalExhibitors: number;
  totalSpeakers: number; totalSessions: number; bookedBooths: number;
  openTasks: number; unreadMessages: number; submissions: number;
  revenue: RevenueSummary;
}

export interface TimeSeriesPoint { date: string; count: number; }
export interface TimeSeries { label: string; points: TimeSeriesPoint[]; }
export interface TopItem { label: string; value: number; secondary?: string; }
export interface FunnelStep { label: string; count: number; }
export interface EngagementSummary {
  messagesSent: number; meetingRequests: number; acceptedConnections: number;
  agendaBookmarks: number; formSubmissions: number; accessScans: number;
}

export const analyticsApi = {
  overview: () => api.get<ApiResponse<Overview>>("/analytics/overview").then(unwrap),
  registrations: (days = 30) =>
    api.get<ApiResponse<TimeSeries>>(`/analytics/registrations?days=${days}`).then(unwrap),
  revenue: (days = 30) =>
    api.get<ApiResponse<TimeSeries>>(`/analytics/revenue?days=${days}`).then(unwrap),
  topSessions: (limit = 5) =>
    api.get<ApiResponse<TopItem[]>>(`/analytics/sessions/top?limit=${limit}`).then(unwrap),
  sessionsByTrack: () =>
    api.get<ApiResponse<TopItem[]>>("/analytics/sessions/by-track").then(unwrap),
  engagement: () => api.get<ApiResponse<EngagementSummary>>("/analytics/engagement").then(unwrap),
  funnel: () => api.get<ApiResponse<FunnelStep[]>>("/analytics/funnel").then(unwrap),
};
