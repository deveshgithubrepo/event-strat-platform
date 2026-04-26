import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { agendaApi, attendeeApi, chatApi, networkingApi, sessionsApi } from "./api";
import type { AgendaEntry, AttendeeProfile, MeetingRequest, SessionView } from "./types";
import { errorMessage } from "../common/api";
import { aiApi } from "../ai/api";
import type { ConnectionRecommendation, SessionRecommendation } from "../ai/api";

export default function Home() {
  const [profile, setProfile] = useState<AttendeeProfile | null>(null);
  const [agenda, setAgenda] = useState<AgendaEntry[]>([]);
  const [upcoming, setUpcoming] = useState<SessionView[]>([]);
  const [requests, setRequests] = useState<MeetingRequest[]>([]);
  const [unread, setUnread] = useState(0);
  const [recSessions, setRecSessions] = useState<SessionRecommendation[]>([]);
  const [recPeople, setRecPeople] = useState<ConnectionRecommendation[]>([]);
  const [err, setErr] = useState<string | null>(null);

  useEffect(() => {
    Promise.all([
      attendeeApi.me(),
      agendaApi.mine(),
      sessionsApi.schedule(),
      networkingApi.list(),
      chatApi.poll(),
      aiApi.sessionRecs(3).catch(() => [] as SessionRecommendation[]),
      aiApi.connectionRecs(3).catch(() => [] as ConnectionRecommendation[]),
    ]).then(([p, a, sessions, reqs, chat, sr, cr]) => {
      setProfile(p);
      setAgenda(a);
      const now = Date.now();
      setUpcoming(sessions
        .filter(s => new Date(s.startsAt).getTime() > now)
        .slice(0, 3));
      setRequests(reqs);
      setUnread(chat.unread);
      setRecSessions(sr);
      setRecPeople(cr);
    }).catch(e => setErr(errorMessage(e)));
  }, []);

  if (err) return <div className="text-red-600 text-sm">{err}</div>;
  if (!profile) return <div className="text-slate-500 text-sm">Loading…</div>;

  const pendingIncoming = requests.filter(r => r.status === "PENDING" && r.recipientId === profile.userId);

  return (
    <div className="space-y-5">
      <div className="bg-gradient-to-br from-brand-600 to-slate-800 rounded-2xl p-5 text-white shadow-md">
        <div className="text-xs uppercase tracking-wide text-white/70">Welcome</div>
        <div className="text-xl font-semibold mt-1">
          {profile.firstName ? `Hi, ${profile.firstName}!` : profile.email}
        </div>
        {profile.headline && <div className="text-sm text-white/80 mt-1">{profile.headline}</div>}
        <div className="grid grid-cols-3 gap-3 mt-4">
          <Stat label="Bookmarked" value={agenda.length} to="/app/agenda" />
          <Stat label="Requests"   value={pendingIncoming.length} to="/app/network" />
          <Stat label="Unread"     value={unread} to="/app/chat" />
        </div>
      </div>

      <Section title="Your next sessions" link={{ to: "/app/agenda", label: "Agenda →" }}>
        {agenda.length === 0 && <Empty>No bookmarks yet — explore the agenda to add some.</Empty>}
        {agenda.slice(0, 3).map(a => <SessionCard key={a.id} s={a.session} bookmarked />)}
      </Section>

      <Section title="Up next" link={{ to: "/app/agenda", label: "All →" }}>
        {upcoming.length === 0 && <Empty>No upcoming sessions.</Empty>}
        {upcoming.map(s => <SessionCard key={s.id} s={s} />)}
      </Section>

      {pendingIncoming.length > 0 && (
        <Section title="Connection requests" link={{ to: "/app/network", label: "All →" }}>
          {pendingIncoming.slice(0, 3).map(r => (
            <div key={r.id} className="bg-white rounded-xl border border-slate-200 p-3">
              <div className="text-sm font-medium text-slate-800">{r.senderName}</div>
              {r.message && <div className="text-xs text-slate-600 mt-0.5 italic">"{r.message}"</div>}
            </div>
          ))}
        </Section>
      )}

      {recSessions.length > 0 && (
        <Section title="✨ Recommended for you">
          {recSessions.map(r => (
            <div key={r.sessionId} className="bg-white rounded-xl border border-slate-200 p-3">
              <div className="text-sm font-medium text-slate-800">{r.title}</div>
              <div className="text-xs text-slate-500 mt-0.5">
                {new Date(r.startsAt).toLocaleString([], { weekday: "short", hour: "2-digit", minute: "2-digit" })}
                {r.trackName && ` · ${r.trackName}`}
              </div>
              <div className="text-xs text-brand-700 mt-1">{r.reason}</div>
            </div>
          ))}
        </Section>
      )}

      {recPeople.length > 0 && (
        <Section title="✨ People you might know" link={{ to: "/app/network", label: "Discover →" }}>
          {recPeople.map(p => (
            <Link key={p.userId} to={`/app/chat/${p.userId}`} className="block bg-white rounded-xl border border-slate-200 p-3 hover:border-slate-300">
              <div className="flex justify-between items-start gap-2">
                <div>
                  <div className="text-sm font-medium text-slate-800">{p.name}</div>
                  {p.headline && <div className="text-xs text-slate-600 mt-0.5">{p.headline}</div>}
                  {p.company && <div className="text-xs text-slate-500">{p.company}</div>}
                </div>
                <div className="text-[10px] text-slate-400">match {p.score}</div>
              </div>
              {p.sharedInterests.length > 0 && (
                <div className="flex flex-wrap gap-1 mt-2">
                  {p.sharedInterests.slice(0, 4).map(t => (
                    <span key={t} className="text-[10px] px-1.5 py-0.5 rounded-full bg-brand-50 text-brand-700 border border-brand-500/20">{t}</span>
                  ))}
                </div>
              )}
            </Link>
          ))}
        </Section>
      )}
    </div>
  );
}

function Stat({ label, value, to }: { label: string; value: number; to: string }) {
  return (
    <Link to={to} className="bg-white/10 hover:bg-white/15 rounded-lg p-2.5 backdrop-blur-sm">
      <div className="text-[10px] uppercase tracking-wide text-white/70">{label}</div>
      <div className="text-2xl font-semibold mt-0.5">{value}</div>
    </Link>
  );
}

function Section({ title, link, children }: { title: string; link?: { to: string; label: string }; children: React.ReactNode }) {
  return (
    <section>
      <div className="flex justify-between items-center mb-2">
        <h2 className="text-sm font-medium text-slate-600 uppercase tracking-wide">{title}</h2>
        {link && <Link to={link.to} className="text-xs text-brand-600 hover:text-brand-700">{link.label}</Link>}
      </div>
      <div className="space-y-2">{children}</div>
    </section>
  );
}

function Empty({ children }: { children: React.ReactNode }) {
  return <div className="bg-white rounded-xl border border-dashed border-slate-300 p-4 text-sm text-slate-500 text-center">{children}</div>;
}

export function SessionCard({ s, bookmarked = false }: { s: SessionView; bookmarked?: boolean }) {
  return (
    <div className="bg-white rounded-xl border border-slate-200 p-3">
      <div className="flex items-start justify-between gap-2">
        <div className="flex-1">
          <div className="text-sm font-medium text-slate-800">{s.title}</div>
          <div className="text-xs text-slate-500 mt-0.5">
            {new Date(s.startsAt).toLocaleString([], { weekday: "short", hour: "2-digit", minute: "2-digit" })}
            {s.room && ` · ${s.room}`}
            {s.trackName && ` · ${s.trackName}`}
          </div>
          {s.speakers.length > 0 && (
            <div className="text-xs text-slate-600 mt-1">
              {s.speakers.map(sp => sp.name).join(", ")}
            </div>
          )}
        </div>
        {bookmarked && <span className="text-xs">★</span>}
      </div>
    </div>
  );
}
