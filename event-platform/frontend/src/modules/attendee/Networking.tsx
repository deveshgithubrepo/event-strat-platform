import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { attendeeApi, networkingApi } from "./api";
import type { AttendeeProfile, DirectoryEntry, MeetingRequest } from "./types";
import { errorMessage } from "../common/api";

export default function Networking() {
  const [tab, setTab] = useState<"discover" | "requests">("discover");
  const [profile, setProfile] = useState<AttendeeProfile | null>(null);
  useEffect(() => { attendeeApi.me().then(setProfile).catch(() => {}); }, []);
  return (
    <div className="space-y-3">
      <div className="flex gap-2">
        {(["discover", "requests"] as const).map(t => (
          <button key={t} onClick={() => setTab(t)}
            className={`flex-1 text-sm rounded-md py-1.5 capitalize ${tab === t ? "bg-brand-600 text-white" : "bg-white border border-slate-300 text-slate-700"}`}>
            {t}
          </button>
        ))}
      </div>
      {tab === "discover" ? <Discover myUserId={profile?.userId} /> : <Requests myUserId={profile?.userId} />}
    </div>
  );
}

function Discover({ myUserId }: { myUserId?: number }) {
  const [q, setQ] = useState("");
  const [results, setResults] = useState<DirectoryEntry[]>([]);
  const [err, setErr] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function search() {
    if (!q.trim()) { setResults([]); return; }
    setBusy(true); setErr(null);
    try { setResults(await attendeeApi.search(q.trim())); }
    catch (e) { setErr(errorMessage(e)); }
    finally { setBusy(false); }
  }

  async function connect(target: DirectoryEntry) {
    const message = prompt(`Send a message to ${target.firstName ?? "this attendee"}?`);
    try {
      await networkingApi.send(target.userId, message ?? undefined);
      alert("Connection request sent");
    } catch (e) { alert(errorMessage(e)); }
  }

  return (
    <div>
      <div className="flex gap-2 mb-3">
        <input value={q} onChange={e => setQ(e.target.value)}
          onKeyDown={e => e.key === "Enter" && search()}
          placeholder="Search by name, company, or headline"
          className="flex-1 rounded-md border border-slate-300 px-3 py-2 text-sm" />
        <button onClick={search} disabled={busy} className="bg-brand-600 hover:bg-brand-700 disabled:opacity-50 text-white text-sm rounded-md px-3">
          {busy ? "…" : "Search"}
        </button>
      </div>
      {err && <div className="text-sm text-red-600 mb-2">{err}</div>}
      <div className="space-y-2">
        {q && results.length === 0 && !busy && <div className="text-sm text-slate-500">No matches.</div>}
        {results.map(r => (
          <div key={r.userId} className="bg-white rounded-xl border border-slate-200 p-3">
            <div className="flex items-start justify-between gap-2">
              <div>
                <div className="text-sm font-medium text-slate-800">
                  {r.firstName} {r.lastName}
                </div>
                {r.headline && <div className="text-xs text-slate-600 mt-0.5">{r.headline}</div>}
                {r.company && <div className="text-xs text-slate-500">{r.roleTitle ?? ""} {r.roleTitle && r.company ? "·" : ""} {r.company}</div>}
                {r.interests.length > 0 && (
                  <div className="flex gap-1 flex-wrap mt-1.5">
                    {r.interests.slice(0, 4).map(t => (
                      <span key={t} className="text-[10px] px-1.5 py-0.5 rounded-full bg-brand-50 text-brand-700 border border-brand-500/20">{t}</span>
                    ))}
                  </div>
                )}
              </div>
              <div className="flex flex-col gap-1">
                {r.userId !== myUserId && (
                  <>
                    <button onClick={() => connect(r)} className="text-xs bg-brand-600 hover:bg-brand-700 text-white rounded-md px-2 py-1 whitespace-nowrap">Connect</button>
                    <Link to={`/app/chat/${r.userId}`} className="text-xs border border-slate-300 hover:border-slate-400 rounded-md px-2 py-1 whitespace-nowrap text-center text-slate-700">Message</Link>
                  </>
                )}
              </div>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}

function Requests({ myUserId }: { myUserId?: number }) {
  const [list, setList] = useState<MeetingRequest[]>([]);
  const [err, setErr] = useState<string | null>(null);

  async function load() {
    try { setList(await networkingApi.list()); }
    catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { load(); }, []);

  async function accept(id: number) { try { await networkingApi.accept(id); load(); } catch (e) { setErr(errorMessage(e)); } }
  async function decline(id: number) { try { await networkingApi.decline(id); load(); } catch (e) { setErr(errorMessage(e)); } }
  async function cancel(id: number) { try { await networkingApi.cancel(id); load(); } catch (e) { setErr(errorMessage(e)); } }

  if (err) return <div className="text-sm text-red-600">{err}</div>;
  if (list.length === 0) return <div className="text-sm text-slate-500 text-center py-6">No connection requests yet.</div>;

  return (
    <div className="space-y-2">
      {list.map(r => {
        const incoming = r.recipientId === myUserId;
        const peerName = incoming ? r.senderName : r.recipientName;
        return (
          <div key={r.id} className="bg-white rounded-xl border border-slate-200 p-3">
            <div className="flex justify-between items-start gap-2">
              <div>
                <div className="text-sm font-medium text-slate-800">{peerName}</div>
                <div className="text-xs text-slate-500">
                  {incoming ? "wants to connect" : "you sent a request"} · {new Date(r.createdAt).toLocaleString()}
                </div>
                {r.message && <p className="text-sm text-slate-700 mt-1 italic">"{r.message}"</p>}
              </div>
              <span className={`text-xs px-2 py-0.5 rounded-full border ${
                r.status === "ACCEPTED" ? "bg-emerald-50 text-emerald-700 border-emerald-200" :
                r.status === "DECLINED" ? "bg-red-50 text-red-700 border-red-200" :
                r.status === "CANCELLED" ? "bg-slate-50 text-slate-500 border-slate-200" :
                "bg-amber-50 text-amber-700 border-amber-200"
              }`}>{r.status}</span>
            </div>
            {r.status === "PENDING" && (
              <div className="flex gap-2 mt-3">
                {incoming && <>
                  <button onClick={() => accept(r.id)} className="text-xs bg-emerald-600 hover:bg-emerald-700 text-white rounded-md px-3 py-1.5">Accept</button>
                  <button onClick={() => decline(r.id)} className="text-xs border border-slate-300 hover:border-slate-400 rounded-md px-3 py-1.5">Decline</button>
                </>}
                {!incoming && <button onClick={() => cancel(r.id)} className="text-xs border border-slate-300 hover:border-slate-400 rounded-md px-3 py-1.5">Cancel</button>}
                {r.status === "PENDING" && (
                  <Link to={`/app/chat/${incoming ? r.senderId : r.recipientId}`} className="text-xs bg-brand-600 hover:bg-brand-700 text-white rounded-md px-3 py-1.5 ml-auto">Message</Link>
                )}
              </div>
            )}
          </div>
        );
      })}
    </div>
  );
}
