export type AbstractStatus = "SUBMITTED" | "UNDER_REVIEW" | "ACCEPTED" | "REJECTED" | "WITHDRAWN";
export type SessionStatus = "DRAFT" | "SCHEDULED" | "CANCELLED" | "COMPLETED";
export type Recommendation = "ACCEPT" | "WEAK_ACCEPT" | "BORDERLINE" | "WEAK_REJECT" | "REJECT";

export interface Track { id: number; name: string; slug: string; description?: string; color: string; ord: number; }
export interface Speaker {
  id: number; userId?: number | null;
  name: string; email?: string | null; title?: string | null; company?: string | null;
  bio?: string | null; photoUrl?: string | null;
  twitter?: string | null; linkedin?: string | null; website?: string | null;
  featured: boolean;
}
export interface AbstractView {
  id: number; submitterUserId?: number; submitterName?: string;
  trackId?: number | null; trackName?: string | null;
  title: string; summary?: string | null; body: string;
  status: AbstractStatus; decisionNotes?: string | null;
  submittedAt: string; decidedAt?: string | null;
  reviewCount: number; averageScore?: number | null;
}
export interface ReviewView {
  id: number; abstractId: number; reviewerUserId: number; reviewerName?: string;
  score?: number | null; recommendation?: Recommendation | null;
  comments?: string | null; submittedAt?: string | null; createdAt: string;
}
export interface SessionView {
  id: number; trackId?: number | null; trackName?: string | null;
  abstractId?: number | null;
  title: string; description?: string | null;
  startsAt: string; endsAt: string; room?: string | null; capacity?: number | null;
  status: SessionStatus; speakers: Speaker[];
}
