import { useEffect, useMemo, useState } from "react";
import { agendaApi, sessionsApi } from "./api";
import type { AgendaEntry, SessionView } from "./types";
import { errorMessage } from "../common/api";

export default function Agenda() {
  const [tab, setTab] = useState<"all" | "mine">("all");
  const [sessions, setSessions] = useState<SessionView[]>([]);
  const [agenda, setAgenda] = useState<AgendaEntry[]>([]);
  const [trackFilter, setTrackFilter] = useState<string>("");
  const [search, setSearch] = useState("");
  const [err, setErr] = useState<string | null>(null);

  async function load() {
    try {
      const [s, a] = await Promise.all([sessionsApi.schedule(), agendaApi.mine()]);
      setSessions(s); setAgenda(a);
    } catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { load(); }, []);

  const tracks = useMemo(() => Array.from(new Set(sessions.map(s => s.trackName).filter(Boolean) as string[])), [sessions]);
  const bookmarkedIds = new Set(agenda.map(a => a.session.id));
  const list: SessionView[] = tab === "mine" ? agenda.map(a => a.session) : sessions;
  const filtered = list.filter(s => {
    if (trackFilter && s.trackName !== trackFilter) return false;
    if (search && !s.title.toLowerCase().includes(search.toLowerCase())) return false;
    return true;
  });

  // Group sessions by date
  const byDate = filtered.reduce<Record<string, SessionView[]>>((acc, s) => {
    const d = new Date(s.startsAt).toLocaleDateString();
    (acc[d] ||= []).push(s);
    return acc;
  }, {});
  const dates = Object.keys(byDate).sort((a, b) => new Date(a).getTime() - new Date(b).getTime());

  async function toggle(s: SessionView) {
    try {
      if (bookmarkedIds.has(s.id)) await agendaApi.unbookmark(s.id);
      else await agendaApi.bookmark(s.id);
      load();
    } catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <div className="space-y-3">
      <div className="flex gap-2">
        {(["all", "mine"] as const).map(t => (
          <button key={t} onClick={() => setTab(t)}
            className={`flex-1 text-sm rounded-md py-1.5 ${tab === t ? "bg-brand-600 text-white" : "bg-white border border-slate-300 text-slate-700"}`}>
            {t === "all" ? "All sessions" : `My agenda (${agenda.length})`}
          </button>
        ))}
      </div>

      <div className="flex gap-2">
        <input placeholder="Search sessions" value={search} onChange={e => setSearch(e.target.value)}
          className="flex-1 rounded-md border border-slate-300 px-3 py-2 text-sm" />
        <select value={trackFilter} onChange={e => setTrackFilter(e.target.value)}
          className="rounded-md border border-slate-300 px-2 py-2 text-sm bg-white">
          <option value="">All tracks</option>
          {tracks.map(t => <option key={t}>{t}</option>)}
        </select>
      </div>

      {err && <div className="text-sm text-red-600">{err}</div>}

      {dates.length === 0 && (
        <div className="bg-white rounded-xl border border-dashed border-slate-300 p-6 text-center text-slate-500 text-sm">
          {tab === "mine" ? "No bookmarks yet." : "No sessions scheduled."}
        </div>
      )}

      {dates.map(d => (
        <section key={d}>
          <h3 className="text-xs font-semibold uppercase tracking-wide text-slate-500 mb-2">
            {new Date(d).toLocaleDateString(undefined, { weekday: "long", month: "short", day: "numeric" })}
          </h3>
          <div className="space-y-2">
            {byDate[d].map(s => (
              <div key={s.id} className="bg-white rounded-xl border border-slate-200 p-3 flex gap-3">
                <div className="flex flex-col items-center text-xs text-slate-500 w-12 flex-shrink-0">
                  <div className="font-mono font-semibold text-slate-800">
                    {new Date(s.startsAt).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })}
                  </div>
                  <div className="text-[10px]">→ {new Date(s.endsAt).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })}</div>
                </div>
                <div className="flex-1 min-w-0">
                  <div className="text-sm font-medium text-slate-800">{s.title}</div>
                  <div className="text-xs text-slate-500 mt-0.5 truncate">
                    {s.room && `${s.room} · `}{s.trackName}
                  </div>
                  {s.speakers.length > 0 && (
                    <div className="text-xs text-slate-600 mt-1 truncate">
                      {s.speakers.map(sp => sp.name).join(", ")}
                    </div>
                  )}
                </div>
                <button onClick={() => toggle(s)}
                  className={`text-lg ${bookmarkedIds.has(s.id) ? "text-amber-500" : "text-slate-300 hover:text-slate-400"}`}
                  aria-label={bookmarkedIds.has(s.id) ? "Remove from agenda" : "Add to agenda"}>
                  ★
                </button>
              </div>
            ))}
          </div>
        </section>
      ))}
    </div>
  );
}
