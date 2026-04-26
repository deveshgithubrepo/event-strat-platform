import { api, unwrap } from "../common/api";
import type { ApiResponse } from "../common/types";

export interface ChatTurn { role: "user" | "assistant" | "system"; content: string; }
export interface ChatResponse { reply: string; live: boolean; }

export interface SessionRecommendation {
  sessionId: number; title: string; trackName?: string; startsAt: string;
  score: number; reason: string;
}
export interface ConnectionRecommendation {
  userId: number; name: string; headline?: string; company?: string;
  score: number; reason: string; sharedInterests: string[];
}
export interface MatchScore {
  userIdA: number; userIdB: number; score: number;
  summary: string; sharedInterests: string[]; conversationStarters: string[];
}
export interface GeneratedEmail { subject: string; body: string; }
export interface GeneratedText { text: string; }

export const aiApi = {
  chat: async (message: string, history: ChatTurn[] = []): Promise<ChatResponse> =>
    unwrap(await api.post<ApiResponse<ChatResponse>>("/ai/chat", { message, history })),
  sessionRecs: async (limit = 5): Promise<SessionRecommendation[]> =>
    unwrap(await api.get<ApiResponse<SessionRecommendation[]>>(`/ai/recommendations/sessions?limit=${limit}`)),
  connectionRecs: async (limit = 5): Promise<ConnectionRecommendation[]> =>
    unwrap(await api.get<ApiResponse<ConnectionRecommendation[]>>(`/ai/recommendations/connections?limit=${limit}`)),
  match: async (userIdA: number, userIdB: number): Promise<MatchScore> =>
    unwrap(await api.post<ApiResponse<MatchScore>>("/ai/match", { userIdA, userIdB })),
  generateEmail: async (body: { purpose: string; audience?: string; tone?: string; keyPoints?: string }): Promise<GeneratedEmail> =>
    unwrap(await api.post<ApiResponse<GeneratedEmail>>("/ai/generate/email", body)),
  generateSession: async (body: { title: string; track?: string; speakerNames?: string; draft?: string }): Promise<GeneratedText> =>
    unwrap(await api.post<ApiResponse<GeneratedText>>("/ai/generate/session-description", body)),
  generateBio: async (body: { name: string; roleTitle?: string; company?: string; highlights?: string }): Promise<GeneratedText> =>
    unwrap(await api.post<ApiResponse<GeneratedText>>("/ai/generate/bio", body)),
};
