import { FormEvent, useEffect, useState } from "react";
import { api, errorMessage, unwrap } from "../common/api";
import type { ApiResponse } from "../common/types";

type TravelType = "FLIGHT" | "HOTEL" | "GROUND" | "OTHER";
type TravelStatus = "REQUESTED" | "APPROVED" | "REJECTED" | "BOOKED" | "COMPLETED" | "CANCELLED";

interface TravelRequest {
  id: number; userId: number; userName: string; userEmail: string;
  type: TravelType; origin?: string; destination?: string;
  departAt?: string; returnAt?: string; status: TravelStatus;
  confirmationRef?: string; costCents?: number; currency?: string;
  notes?: string; requestedAt: string; approvedAt?: string; approvedByName?: string;
}

interface PagedResponse<T> { items: T[]; }

const travelApi = {
  mine: async (): Promise<TravelRequest[]> =>
    unwrap(await api.get<ApiResponse<TravelRequest[]>>("/travel/me")),
  all: async (): Promise<TravelRequest[]> => {
    const res = await api.get<ApiResponse<PagedResponse<TravelRequest>>>("/travel?size=100");
    return unwrap(res).items;
  },
  submit: async (body: { type: TravelType; origin?: string; destination?: string; departAt?: string; returnAt?: string; notes?: string }) =>
    unwrap(await api.post<ApiResponse<TravelRequest>>("/travel", body)),
  decide: async (id: number, body: { status: "APPROVED" | "REJECTED"; notes?: string }) =>
    unwrap(await api.post<ApiResponse<TravelRequest>>(`/travel/${id}/decision`, body)),
  book: async (id: number, body: { confirmationRef: string; costCents?: number; currency?: string }) =>
    unwrap(await api.post<ApiResponse<TravelRequest>>(`/travel/${id}/book`, body)),
  cancel: async (id: number) =>
    unwrap(await api.post<ApiResponse<TravelRequest>>(`/travel/${id}/cancel`, {})),
  complete: async (id: number) =>
    unwrap(await api.post<ApiResponse<TravelRequest>>(`/travel/${id}/complete`, {})),
};

export default function TravelHub() {
  const [tab, setTab] = useState<"mine" | "queue">("mine");
  return (
    <div className="max-w-5xl mx-auto px-6 py-8">
      <h1 className="text-2xl font-semibold text-slate-800 mb-6">Travel Hub</h1>
      <div className="border-b border-slate-200 mb-6 flex gap-6">
        {(["mine", "queue"] as const).map(t => (
          <button key={t} onClick={() => setTab(t)}
            className={`pb-3 text-sm font-medium ${tab === t ? "text-brand-700 border-b-2 border-brand-600" : "text-slate-500"}`}>
            {t === "mine" ? "My requests" : "Approval queue"}
          </button>
        ))}
      </div>
      {tab === "mine" ? <Mine /> : <Queue />}
    </div>
  );
}

function Mine() {
  const [list, setList] = useState<TravelRequest[]>([]);
  const [err, setErr] = useState<string | null>(null);
  const [creating, setCreating] = useState(false);

  async function load() {
    try { setList(await travelApi.mine()); }
    catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { load(); }, []);

  async function cancel(id: number) {
    if (!confirm("Cancel this request?")) return;
    try { await travelApi.cancel(id); load(); }
    catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <div>
      <div className="flex justify-end mb-3">
        <button onClick={() => setCreating(!creating)} className="bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-1.5">
          {creating ? "Cancel" : "+ New travel request"}
        </button>
      </div>
      {creating && <NewRequestForm onSaved={() => { setCreating(false); load(); }} />}
      {err && <div className="mb-3 text-sm text-red-600">{err}</div>}
      <div className="space-y-2">
        {list.length === 0 && <div className="text-slate-500">No travel requests yet.</div>}
        {list.map(t => <TravelRow key={t.id} t={t} actions={t.status === "REQUESTED" || t.status === "APPROVED" ? <button onClick={() => cancel(t.id)} className="text-xs border border-slate-300 hover:border-slate-400 rounded-md px-2 py-1">Cancel</button> : null} />)}
      </div>
    </div>
  );
}

function NewRequestForm({ onSaved }: { onSaved: () => void }) {
  const [draft, setDraft] = useState({
    type: "FLIGHT" as TravelType,
    origin: "", destination: "",
    departAt: "", returnAt: "", notes: "",
  });
  const [err, setErr] = useState<string | null>(null);
  async function submit(e: FormEvent) {
    e.preventDefault();
    try {
      await travelApi.submit({
        type: draft.type, origin: draft.origin || undefined, destination: draft.destination || undefined,
        departAt: draft.departAt ? new Date(draft.departAt).toISOString() : undefined,
        returnAt: draft.returnAt ? new Date(draft.returnAt).toISOString() : undefined,
        notes: draft.notes || undefined,
      });
      onSaved();
    } catch (e) { setErr(errorMessage(e)); }
  }
  return (
    <form onSubmit={submit} className="bg-white border border-slate-200 rounded-lg p-4 mb-4 grid grid-cols-1 md:grid-cols-2 gap-2">
      <select value={draft.type} onChange={e => setDraft({ ...draft, type: e.target.value as TravelType })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm bg-white md:col-span-2">
        <option>FLIGHT</option><option>HOTEL</option><option>GROUND</option><option>OTHER</option>
      </select>
      <input placeholder="Origin" value={draft.origin} onChange={e => setDraft({ ...draft, origin: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
      <input placeholder="Destination" value={draft.destination} onChange={e => setDraft({ ...draft, destination: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
      <input type="datetime-local" value={draft.departAt} onChange={e => setDraft({ ...draft, departAt: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
      <input type="datetime-local" value={draft.returnAt} onChange={e => setDraft({ ...draft, returnAt: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
      <textarea rows={2} placeholder="Notes" value={draft.notes} onChange={e => setDraft({ ...draft, notes: e.target.value })} className="md:col-span-2 border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
      {err && <div className="text-sm text-red-600 md:col-span-2">{err}</div>}
      <button className="md:col-span-2 bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-1.5">Submit</button>
    </form>
  );
}

function Queue() {
  const [list, setList] = useState<TravelRequest[]>([]);
  const [err, setErr] = useState<string | null>(null);

  async function load() {
    try { setList(await travelApi.all()); }
    catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { load(); }, []);

  async function decide(id: number, status: "APPROVED" | "REJECTED") {
    const notes = prompt("Notes (optional)");
    try { await travelApi.decide(id, { status, notes: notes ?? undefined }); load(); }
    catch (e) { setErr(errorMessage(e)); }
  }

  async function book(id: number) {
    const ref = prompt("Booking confirmation reference"); if (!ref) return;
    const costStr = prompt("Cost (e.g. 450.00) — optional");
    const costCents = costStr ? Math.round(parseFloat(costStr) * 100) : undefined;
    try { await travelApi.book(id, { confirmationRef: ref, costCents }); load(); }
    catch (e) { setErr(errorMessage(e)); }
  }

  async function complete(id: number) {
    try { await travelApi.complete(id); load(); }
    catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <div>
      {err && <div className="mb-3 text-sm text-red-600">{err}</div>}
      <div className="space-y-2">
        {list.length === 0 && <div className="text-slate-500">No travel requests in queue.</div>}
        {list.map(t => (
          <TravelRow key={t.id} t={t} actions={
            <div className="flex gap-1">
              {t.status === "REQUESTED" && <>
                <button onClick={() => decide(t.id, "APPROVED")} className="text-xs bg-emerald-600 hover:bg-emerald-700 text-white rounded-md px-2 py-1">Approve</button>
                <button onClick={() => decide(t.id, "REJECTED")} className="text-xs bg-red-600 hover:bg-red-700 text-white rounded-md px-2 py-1">Reject</button>
              </>}
              {t.status === "APPROVED" && <button onClick={() => book(t.id)} className="text-xs bg-brand-600 hover:bg-brand-700 text-white rounded-md px-2 py-1">Book</button>}
              {t.status === "BOOKED" && <button onClick={() => complete(t.id)} className="text-xs border border-slate-300 hover:border-slate-400 rounded-md px-2 py-1">Mark complete</button>}
            </div>
          } showSubmitter />
        ))}
      </div>
    </div>
  );
}

function TravelRow({ t, actions, showSubmitter = false }: { t: TravelRequest; actions?: React.ReactNode; showSubmitter?: boolean }) {
  return (
    <div className="bg-white border border-slate-200 rounded-lg p-4">
      <div className="flex justify-between items-start gap-3">
        <div>
          <div className="text-sm font-medium text-slate-800">{t.type} · {t.origin ?? "?"} → {t.destination ?? "?"}</div>
          <div className="text-xs text-slate-500">
            {showSubmitter && <>For {t.userName} · </>}
            Submitted {new Date(t.requestedAt).toLocaleString()}
            {t.departAt && <> · Departs {new Date(t.departAt).toLocaleString()}</>}
          </div>
          {t.notes && <p className="text-xs text-slate-600 mt-1 italic">"{t.notes}"</p>}
          {t.confirmationRef && <p className="text-xs text-slate-600 mt-1">Confirmation: <span className="font-mono">{t.confirmationRef}</span></p>}
        </div>
        <div className="flex flex-col items-end gap-2">
          <span className={`text-xs px-2 py-0.5 rounded-full border ${
            t.status === "APPROVED" ? "bg-emerald-50 text-emerald-700 border-emerald-200" :
            t.status === "BOOKED" ? "bg-brand-50 text-brand-700 border-brand-500/30" :
            t.status === "COMPLETED" ? "bg-slate-100 text-slate-700 border-slate-200" :
            t.status === "REJECTED" || t.status === "CANCELLED" ? "bg-red-50 text-red-700 border-red-200" :
            "bg-amber-50 text-amber-700 border-amber-200"
          }`}>{t.status}</span>
          {actions}
        </div>
      </div>
    </div>
  );
}
