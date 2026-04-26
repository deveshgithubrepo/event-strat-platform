import { api, unwrap } from "../common/api";
import type { ApiResponse } from "../common/types";

export type TaskStatus = "TODO" | "IN_PROGRESS" | "BLOCKED" | "DONE" | "CANCELLED";
export type TaskPriority = "LOW" | "NORMAL" | "HIGH" | "URGENT";
export type TaskCategory = "SETUP" | "BREAKDOWN" | "AV" | "SECURITY" | "MEDICAL" | "GUEST_SERVICES" | "LOGISTICS" | "OTHER";

export interface StaffTask {
  id: number; title: string; description?: string;
  category?: TaskCategory; status: TaskStatus; priority: TaskPriority;
  assigneeId?: number | null; assigneeName?: string | null; assigneeEmail?: string | null;
  createdById?: number | null; createdByName?: string | null;
  location?: string; dueAt?: string; completedAt?: string;
  completionNotes?: string; createdAt: string; updatedAt: string;
}

export interface TaskBoardSummary {
  todo: number; inProgress: number; blocked: number; done: number; cancelled: number;
}

export interface AccessLog {
  id: number; qrToken: string; holderName?: string; holderRole?: string;
  gate?: string; scannedById?: number; scannedByName?: string;
  granted: boolean; reason?: string; scannedAt: string;
}

export interface ScanResult { granted: boolean; reason: string; log: AccessLog; }

interface PagedResponse<T> { items: T[]; }

export const tasksApi = {
  list: async (status?: TaskStatus): Promise<StaffTask[]> => {
    const q = status ? `&status=${status}` : "";
    const res = await api.get<ApiResponse<PagedResponse<StaffTask>>>(`/tasks?size=200${q}`);
    return unwrap(res).items;
  },
  mine: async (): Promise<StaffTask[]> =>
    unwrap(await api.get<ApiResponse<StaffTask[]>>("/tasks/me")),
  summary: async (): Promise<TaskBoardSummary> =>
    unwrap(await api.get<ApiResponse<TaskBoardSummary>>("/tasks/summary")),
  create: async (body: Partial<StaffTask>) =>
    unwrap(await api.post<ApiResponse<StaffTask>>("/tasks", body)),
  update: async (id: number, body: Partial<StaffTask>) =>
    unwrap(await api.put<ApiResponse<StaffTask>>(`/tasks/${id}`, body)),
  autoAssign: async (id: number) =>
    unwrap(await api.post<ApiResponse<StaffTask>>(`/tasks/${id}/auto-assign`, {})),
  remove: async (id: number) => api.delete(`/tasks/${id}`),
};

export const accessApi = {
  scan: async (qrToken: string, gate?: string): Promise<ScanResult> =>
    unwrap(await api.post<ApiResponse<ScanResult>>("/access/scan", { qrToken, gate })),
  logs: async (): Promise<AccessLog[]> => {
    const res = await api.get<ApiResponse<PagedResponse<AccessLog>>>("/access/logs?size=100");
    return unwrap(res).items;
  },
};
