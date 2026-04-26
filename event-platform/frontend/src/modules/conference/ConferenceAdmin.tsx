import { FormEvent, useEffect, useState } from "react";
import { abstractsApi, reviewsApi, sessionsApi, speakersApi, tracksApi } from "./api";
import type { AbstractStatus, AbstractView, ReviewView, SessionView, Speaker, Track } from "./types";
import { errorMessage } from "../common/api";

export default function ConferenceAdmin() {
  const [tab, setTab] = useState<"tracks" | "abstracts" | "speakers" | "sessions">("tracks");
  return (
    <div className="max-w-6xl mx-auto px-6 py-8">
      <h1 className="text-2xl font-semibold text-slate-800 mb-6">Conference admin</h1>
      <div className="border-b border-slate-200 mb-6 flex gap-6">
        {(["tracks", "abstracts", "speakers", "sessions"] as const).map(t => (
          <button key={t} onClick={() => setTab(t)}
            className={`pb-3 text-sm font-medium capitalize ${tab === t ? "text-brand-700 border-b-2 border-brand-600" : "text-slate-500"}`}>
            {t}
          </button>
        ))}
      </div>
      {tab === "tracks" && <TracksPanel />}
      {tab === "abstracts" && <AbstractsPanel />}
      {tab === "speakers" && <SpeakersPanel />}
      {tab === "sessions" && <SessionsPanel />}
    </div>
  );
}

function TracksPanel() {
  const [tracks, setTracks] = useState<Track[]>([]);
  const [name, setName] = useState(""); const [slug, setSlug] = useState(""); const [color, setColor] = useState("#2563eb");
  const [err, setErr] = useState<string | null>(null);
  async function load() { try { setTracks(await tracksApi.list()); } catch (e) { setErr(errorMessage(e)); } }
  useEffect(() => { load(); }, []);
  async function add(e: FormEvent) {
    e.preventDefault();
    try { await tracksApi.create({ name, slug, color }); setName(""); setSlug(""); load(); }
    catch (e) { setErr(errorMessage(e)); }
  }
  async function remove(id: number) { if (confirm("Delete this track?")) { try { await tracksApi.remove(id); load(); } catch (e) { setErr(errorMessage(e)); } } }
  return (
    <div>
      {err && <div className="mb-3 text-sm text-red-600">{err}</div>}
      <form onSubmit={add} className="bg-white border border-slate-200 rounded-lg p-4 mb-4 grid grid-cols-1 md:grid-cols-4 gap-2">
        <input placeholder="Name" value={name} onChange={e => setName(e.target.value)} required className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
        <input placeholder="slug" value={slug} onChange={e => setSlug(e.target.value)} required pattern="^[a-z0-9](?:[a-z0-9-]*[a-z0-9])?$" className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
        <input type="color" value={color} onChange={e => setColor(e.target.value)} className="h-9 w-full" />
        <button className="bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-1.5">Add track</button>
      </form>
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
        {tracks.map(t => (
          <div key={t.id} className="bg-white border border-slate-200 rounded-lg p-4 flex items-center gap-3">
            <span className="w-3 h-3 rounded-full" style={{ background: t.color }} />
            <div className="flex-1">
              <div className="font-medium text-slate-800">{t.name}</div>
              <div className="text-xs text-slate-500">{t.slug}</div>
            </div>
            <button onClick={() => remove(t.id)} className="text-xs text-red-600 hover:text-red-700">Delete</button>
          </div>
        ))}
      </div>
    </div>
  );
}

function AbstractsPanel() {
  const [filter, setFilter] = useState<AbstractStatus | "ALL">("ALL");
  const [abstracts, setAbstracts] = useState<AbstractView[]>([]);
  const [active, setActive] = useState<AbstractView | null>(null);
  const [tracks, setTracks] = useState<Track[]>([]);
  const [err, setErr] = useState<string | null>(null);

  async function load() {
    try {
      const status = filter === "ALL" ? undefined : filter;
      setAbstracts(await abstractsApi.list(status));
      setTracks(await tracksApi.list());
    } catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { load(); }, [filter]);

  async function decide(id: number, status: AbstractStatus) {
    const decisionNotes = prompt("Decision notes (optional)");
    try {
      await abstractsApi.decide(id, { status, decisionNotes: decisionNotes ?? undefined });
      load();
    } catch (e) { setErr(errorMessage(e)); }
  }

  async function submitNew() {
    const title = prompt("Abstract title"); if (!title) return;
    const summary = prompt("Short summary (optional)") ?? "";
    const body = prompt("Full abstract body"); if (!body) return;
    const trackChoice = tracks.length === 0 ? null : prompt("Track slug (" + tracks.map(t => t.slug).join(", ") + ") — leave blank for none");
    const trackId = trackChoice ? tracks.find(t => t.slug === trackChoice)?.id : undefined;
    try { await abstractsApi.submit({ title, summary, body, trackId }); load(); }
    catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
      <div className="lg:col-span-2">
        <div className="flex justify-between items-center mb-3">
          <select value={filter} onChange={e => setFilter(e.target.value as AbstractStatus | "ALL")}
            className="border border-slate-300 rounded-md text-sm px-2 py-1 bg-white">
            <option value="ALL">All</option>
            <option value="SUBMITTED">SUBMITTED</option>
            <option value="UNDER_REVIEW">UNDER_REVIEW</option>
            <option value="ACCEPTED">ACCEPTED</option>
            <option value="REJECTED">REJECTED</option>
          </select>
          <button onClick={submitNew} className="bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-1.5">+ Submit abstract</button>
        </div>
        {err && <div className="mb-3 text-sm text-red-600">{err}</div>}
        <div className="space-y-2">
          {abstracts.length === 0 && <div className="text-slate-500">No abstracts.</div>}
          {abstracts.map(a => (
            <div key={a.id} onClick={() => setActive(a)}
              className={`bg-white border rounded-lg p-4 cursor-pointer transition ${active?.id === a.id ? "border-brand-500 ring-1 ring-brand-500" : "border-slate-200 hover:border-slate-300"}`}>
              <div className="flex justify-between items-start gap-3">
                <div>
                  <div className="font-medium text-slate-800">{a.title}</div>
                  <div className="text-xs text-slate-500">{a.submitterName ?? "—"} · {a.trackName ?? "no track"}</div>
                </div>
                <span className={`text-xs px-2 py-0.5 rounded-full border ${
                  a.status === "ACCEPTED" ? "bg-emerald-50 text-emerald-700 border-emerald-200" :
                  a.status === "REJECTED" ? "bg-red-50 text-red-700 border-red-200" :
                  a.status === "UNDER_REVIEW" ? "bg-amber-50 text-amber-700 border-amber-200" :
                  "bg-slate-50 text-slate-600 border-slate-200"
                }`}>{a.status}</span>
              </div>
              <div className="text-xs text-slate-500 mt-2">
                {a.reviewCount} review{a.reviewCount === 1 ? "" : "s"}
                {a.averageScore != null && <> · avg score {a.averageScore.toFixed(1)}</>}
              </div>
            </div>
          ))}
        </div>
      </div>
      <aside>
        <div className="bg-white border border-slate-200 rounded-lg p-4 sticky top-6">
          {!active && <div className="text-sm text-slate-500">Select an abstract to view, review, and decide.</div>}
          {active && <AbstractDetail abstract={active} onDecide={decide} onChanged={load} />}
        </div>
      </aside>
    </div>
  );
}

function AbstractDetail({ abstract: a, onDecide, onChanged }: { abstract: AbstractView; onDecide: (id: number, s: AbstractStatus) => void; onChanged: () => void }) {
  const [reviews, setReviews] = useState<ReviewView[]>([]);
  const [score, setScore] = useState<number | "">(""); const [rec, setRec] = useState(""); const [comments, setComments] = useState("");
  const [err, setErr] = useState<string | null>(null);

  async function load() { try { setReviews(await reviewsApi.forAbstract(a.id)); } catch (e) { setErr(errorMessage(e)); } }
  useEffect(() => { load(); setScore(""); setRec(""); setComments(""); }, [a.id]);

  async function submitReview() {
    try {
      await reviewsApi.upsert(a.id, {
        score: score === "" ? undefined : Number(score),
        recommendation: rec || undefined,
        comments: comments || undefined,
      });
      setScore(""); setRec(""); setComments("");
      load(); onChanged();
    } catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <div className="space-y-4 text-sm">
      <div>
        <h3 className="font-semibold text-slate-800">{a.title}</h3>
        <p className="text-xs text-slate-500 mb-2">{a.submitterName} · submitted {new Date(a.submittedAt).toLocaleString()}</p>
        {a.summary && <p className="text-slate-700 italic">{a.summary}</p>}
        <p className="text-slate-700 whitespace-pre-line mt-2">{a.body}</p>
      </div>

      {err && <div className="text-red-600 text-xs">{err}</div>}

      <div className="border-t pt-3">
        <h4 className="text-xs uppercase tracking-wide text-slate-500 mb-2">Reviews ({reviews.length})</h4>
        <div className="space-y-2 mb-3">
          {reviews.map(r => (
            <div key={r.id} className="bg-slate-50 border border-slate-200 rounded-md p-2">
              <div className="flex justify-between text-xs text-slate-500">
                <span>{r.reviewerName}</span>
                <span>{r.score != null && `${r.score}/5`} {r.recommendation && `· ${r.recommendation}`}</span>
              </div>
              {r.comments && <p className="text-slate-700 mt-1">{r.comments}</p>}
            </div>
          ))}
        </div>
        <div className="border border-slate-200 rounded-md p-2 space-y-2">
          <div className="flex gap-2">
            <select value={score} onChange={e => setScore(e.target.value === "" ? "" : Number(e.target.value))} className="border border-slate-300 rounded-md text-sm px-2 py-1 bg-white">
              <option value="">Score…</option>
              {[1, 2, 3, 4, 5].map(n => <option key={n} value={n}>{n}</option>)}
            </select>
            <select value={rec} onChange={e => setRec(e.target.value)} className="flex-1 border border-slate-300 rounded-md text-sm px-2 py-1 bg-white">
              <option value="">Recommendation…</option>
              <option value="ACCEPT">ACCEPT</option>
              <option value="WEAK_ACCEPT">WEAK_ACCEPT</option>
              <option value="BORDERLINE">BORDERLINE</option>
              <option value="WEAK_REJECT">WEAK_REJECT</option>
              <option value="REJECT">REJECT</option>
            </select>
          </div>
          <textarea rows={2} placeholder="Comments…" value={comments} onChange={e => setComments(e.target.value)} className="w-full border border-slate-300 rounded-md text-sm px-2 py-1" />
          <button onClick={submitReview} className="w-full bg-brand-600 hover:bg-brand-700 text-white text-xs rounded-md py-1.5">Submit review</button>
        </div>
      </div>

      <div className="border-t pt-3 flex gap-2">
        <button onClick={() => onDecide(a.id, "ACCEPTED")} className="flex-1 bg-emerald-600 hover:bg-emerald-700 text-white text-xs rounded-md py-1.5">Accept</button>
        <button onClick={() => onDecide(a.id, "REJECTED")} className="flex-1 bg-red-600 hover:bg-red-700 text-white text-xs rounded-md py-1.5">Reject</button>
      </div>
    </div>
  );
}

function SpeakersPanel() {
  const [list, setList] = useState<Speaker[]>([]);
  const [name, setName] = useState(""); const [title, setTitle] = useState(""); const [company, setCompany] = useState(""); const [bio, setBio] = useState("");
  const [err, setErr] = useState<string | null>(null);
  async function load() { try { setList(await speakersApi.list()); } catch (e) { setErr(errorMessage(e)); } }
  useEffect(() => { load(); }, []);
  async function add() {
    if (!name) return;
    try { await speakersApi.create({ name, title, company, bio }); setName(""); setTitle(""); setCompany(""); setBio(""); load(); }
    catch (e) { setErr(errorMessage(e)); }
  }
  async function feature(s: Speaker) {
    try { await speakersApi.update(s.id, { featured: !s.featured }); load(); }
    catch (e) { setErr(errorMessage(e)); }
  }
  async function remove(id: number) { if (confirm("Delete?")) { try { await speakersApi.remove(id); load(); } catch (e) { setErr(errorMessage(e)); } } }
  return (
    <div>
      {err && <div className="mb-3 text-sm text-red-600">{err}</div>}
      <div className="bg-white border border-slate-200 rounded-lg p-4 mb-4 grid grid-cols-1 md:grid-cols-4 gap-2">
        <input placeholder="Name" value={name} onChange={e => setName(e.target.value)} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
        <input placeholder="Title" value={title} onChange={e => setTitle(e.target.value)} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
        <input placeholder="Company" value={company} onChange={e => setCompany(e.target.value)} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
        <button onClick={add} className="bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-1.5">+ Add speaker</button>
        <textarea placeholder="Bio" value={bio} onChange={e => setBio(e.target.value)} rows={2} className="md:col-span-4 border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
      </div>
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
        {list.map(s => (
          <div key={s.id} className="bg-white border border-slate-200 rounded-lg p-4">
            <div className="flex items-start gap-3">
              {s.photoUrl ? <img src={s.photoUrl} alt="" className="w-12 h-12 rounded-full object-cover" /> : <div className="w-12 h-12 rounded-full bg-slate-200" />}
              <div className="flex-1">
                <div className="font-medium text-slate-800">{s.name}</div>
                <div className="text-xs text-slate-500">{s.title}{s.company && ` · ${s.company}`}</div>
              </div>
              {s.featured && <span className="text-[10px] uppercase tracking-wide text-amber-700 bg-amber-50 border border-amber-200 px-2 py-0.5 rounded-full">FEATURED</span>}
            </div>
            {s.bio && <p className="text-xs text-slate-600 mt-2 line-clamp-2">{s.bio}</p>}
            <div className="flex gap-2 mt-3">
              <button onClick={() => feature(s)} className="text-xs border border-slate-300 hover:border-slate-400 rounded-md px-2 py-1">{s.featured ? "Unfeature" : "Feature"}</button>
              <button onClick={() => remove(s.id)} className="text-xs text-red-600 hover:text-red-700">Delete</button>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}

function SessionsPanel() {
  const [sessions, setSessions] = useState<SessionView[]>([]);
  const [tracks, setTracks] = useState<Track[]>([]);
  const [speakers, setSpeakers] = useState<Speaker[]>([]);
  const [creating, setCreating] = useState(false);
  const [draft, setDraft] = useState({
    title: "", description: "",
    startsAt: "", endsAt: "", room: "",
    capacity: "" as number | "",
    trackId: "" as number | "",
    speakerIds: [] as number[],
  });
  const [err, setErr] = useState<string | null>(null);

  async function load() {
    try {
      const [s, t, sp] = await Promise.all([sessionsApi.schedule(), tracksApi.list(), speakersApi.list()]);
      setSessions(s); setTracks(t); setSpeakers(sp);
    } catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { load(); }, []);

  async function create(e: FormEvent) {
    e.preventDefault();
    try {
      await sessionsApi.create({
        title: draft.title, description: draft.description || undefined,
        startsAt: new Date(draft.startsAt).toISOString(),
        endsAt: new Date(draft.endsAt).toISOString(),
        room: draft.room || undefined,
        capacity: draft.capacity === "" ? undefined : Number(draft.capacity),
        trackId: draft.trackId === "" ? undefined : Number(draft.trackId),
        speakerIds: draft.speakerIds,
      });
      setDraft({ title: "", description: "", startsAt: "", endsAt: "", room: "", capacity: "", trackId: "", speakerIds: [] });
      setCreating(false); load();
    } catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <div>
      {err && <div className="mb-3 text-sm text-red-600">{err}</div>}
      <div className="flex justify-end mb-3">
        <button onClick={() => setCreating(!creating)} className="bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-1.5">
          {creating ? "Cancel" : "+ New session"}
        </button>
      </div>

      {creating && (
        <form onSubmit={create} className="bg-white border border-slate-200 rounded-lg p-4 mb-4 space-y-3">
          <div className="grid grid-cols-1 md:grid-cols-2 gap-2">
            <input placeholder="Title" required value={draft.title} onChange={e => setDraft({ ...draft, title: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
            <input placeholder="Room" value={draft.room} onChange={e => setDraft({ ...draft, room: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
            <input type="datetime-local" required value={draft.startsAt} onChange={e => setDraft({ ...draft, startsAt: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
            <input type="datetime-local" required value={draft.endsAt} onChange={e => setDraft({ ...draft, endsAt: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
            <select value={draft.trackId} onChange={e => setDraft({ ...draft, trackId: e.target.value === "" ? "" : Number(e.target.value) })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm bg-white">
              <option value="">No track</option>
              {tracks.map(t => <option key={t.id} value={t.id}>{t.name}</option>)}
            </select>
            <input type="number" min={1} placeholder="Capacity" value={draft.capacity} onChange={e => setDraft({ ...draft, capacity: e.target.value === "" ? "" : Number(e.target.value) })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
          </div>
          <textarea placeholder="Description" rows={2} value={draft.description} onChange={e => setDraft({ ...draft, description: e.target.value })} className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
          <div>
            <div className="text-xs uppercase tracking-wide text-slate-500 mb-1">Speakers</div>
            <select multiple value={draft.speakerIds.map(String)}
              onChange={e => setDraft({ ...draft, speakerIds: Array.from(e.target.selectedOptions).map(o => Number(o.value)) })}
              className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm bg-white" size={Math.min(6, Math.max(2, speakers.length))}>
              {speakers.map(s => <option key={s.id} value={s.id}>{s.name}{s.company && ` · ${s.company}`}</option>)}
            </select>
          </div>
          <button className="bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-1.5">Create session</button>
        </form>
      )}

      <div className="space-y-3">
        {sessions.length === 0 && <div className="text-slate-500">No sessions scheduled yet.</div>}
        {sessions.map(s => (
          <div key={s.id} className="bg-white border border-slate-200 rounded-lg p-4">
            <div className="flex justify-between items-start gap-3">
              <div>
                <div className="font-medium text-slate-800">{s.title}</div>
                <div className="text-xs text-slate-500">
                  {new Date(s.startsAt).toLocaleString()} → {new Date(s.endsAt).toLocaleTimeString()}
                  {s.room && ` · ${s.room}`}
                  {s.trackName && ` · ${s.trackName}`}
                </div>
                {s.speakers.length > 0 && (
                  <div className="text-xs text-slate-600 mt-1">
                    Speakers: {s.speakers.map(sp => sp.name).join(", ")}
                  </div>
                )}
              </div>
              <span className={`text-xs px-2 py-0.5 rounded-full border ${
                s.status === "SCHEDULED" ? "bg-emerald-50 text-emerald-700 border-emerald-200" :
                s.status === "CANCELLED" ? "bg-red-50 text-red-700 border-red-200" :
                "bg-slate-50 text-slate-600 border-slate-200"
              }`}>{s.status}</span>
            </div>
            {s.description && <p className="text-sm text-slate-600 mt-2">{s.description}</p>}
          </div>
        ))}
      </div>
    </div>
  );
}
