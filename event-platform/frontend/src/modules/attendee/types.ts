export interface AttendeeProfile {
  id: number; userId: number; email: string;
  firstName?: string | null; lastName?: string | null;
  headline?: string | null; company?: string | null;
  roleTitle?: string | null; location?: string | null;
  interests: string[]; lookingFor: string[];
  badgeToken: string; badgeImageUrl: string;
  allowNetworking: boolean;
}

export interface DirectoryEntry {
  userId: number; firstName?: string; lastName?: string;
  headline?: string; company?: string; roleTitle?: string;
  location?: string; interests: string[];
}

export interface SessionView {
  id: number; trackId?: number | null; trackName?: string | null;
  abstractId?: number | null;
  title: string; description?: string | null;
  startsAt: string; endsAt: string; room?: string | null; capacity?: number | null;
  status: "DRAFT" | "SCHEDULED" | "CANCELLED" | "COMPLETED";
  speakers: { id: number; name: string; title?: string; company?: string; photoUrl?: string }[];
}

export interface AgendaEntry {
  id: number; bookmarkedAt: string; attended: boolean; session: SessionView;
}

export type MeetingStatus = "PENDING" | "ACCEPTED" | "DECLINED" | "CANCELLED";
export interface MeetingRequest {
  id: number; status: MeetingStatus;
  senderId: number; senderName: string;
  recipientId: number; recipientName: string;
  message?: string; proposedAt?: string; location?: string;
  createdAt: string; respondedAt?: string;
}

export interface ChatMessage {
  id: number; senderId: number; senderName: string; recipientId: number;
  body: string; sentAt: string; readAt?: string; mine: boolean;
}

export interface ThreadSummary {
  peerId: number; peerName: string; lastMessage?: string; lastAt: string; unread: number;
}
