import { FormEvent, useEffect, useState } from "react";
import { seatsApi, vipsApi, zonesApi } from "./api";
import type { Seat, SeatStatus, Tier, Vip, Zone, ZoneType } from "./api";
import { errorMessage } from "../common/api";

export default function SeatingManager() {
  const [tab, setTab] = useState<"map" | "vips">("map");
  return (
    <div className="max-w-6xl mx-auto px-6 py-8">
      <h1 className="text-2xl font-semibold text-slate-800 mb-6">VIP & Seating</h1>
      <div className="border-b border-slate-200 mb-6 flex gap-6">
        {(["map", "vips"] as const).map(t => (
          <button key={t} onClick={() => setTab(t)}
            className={`pb-3 text-sm font-medium capitalize ${tab === t ? "text-brand-700 border-b-2 border-brand-600" : "text-slate-500"}`}>
            {t === "map" ? "Zones & seats" : "VIP profiles"}
          </button>
        ))}
      </div>
      {tab === "map" ? <ZoneMap /> : <VipPanel />}
    </div>
  );
}

function ZoneMap() {
  const [zones, setZones] = useState<Zone[]>([]);
  const [activeZone, setActiveZone] = useState<Zone | null>(null);
  const [seats, setSeats] = useState<Seat[]>([]);
  const [err, setErr] = useState<string | null>(null);
  const [creatingZone, setCreatingZone] = useState(false);

  async function loadZones() {
    try {
      const list = await zonesApi.list();
      setZones(list);
      if (!activeZone && list.length > 0) setActiveZone(list[0]);
    } catch (e) { setErr(errorMessage(e)); }
  }
  async function loadSeats(zoneId: number) {
    try { setSeats(await seatsApi.list(zoneId)); }
    catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { loadZones(); }, []);
  useEffect(() => { if (activeZone) loadSeats(activeZone.id); }, [activeZone?.id]);

  async function assignSeat(seat: Seat) {
    const userId = prompt("Assign to user id:");
    if (!userId) return;
    try { await seatsApi.assign(seat.id, Number(userId)); loadSeats(activeZone!.id); loadZones(); }
    catch (e) { setErr(errorMessage(e)); }
  }
  async function unassign(seat: Seat) {
    if (!confirm("Unassign this seat?")) return;
    try { await seatsApi.unassign(seat.id); loadSeats(activeZone!.id); loadZones(); }
    catch (e) { setErr(errorMessage(e)); }
  }
  async function checkIn(seat: Seat) {
    try { await seatsApi.checkIn(seat.id); loadSeats(activeZone!.id); }
    catch (e) { setErr(errorMessage(e)); }
  }
  async function toggleBlock(seat: Seat) {
    try { await seatsApi.block(seat.id, seat.status !== "BLOCKED"); loadSeats(activeZone!.id); }
    catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <div className="grid grid-cols-1 lg:grid-cols-4 gap-6">
      <div className="lg:col-span-1 space-y-3">
        <div className="flex justify-between items-center">
          <h2 className="text-sm font-medium text-slate-600 uppercase tracking-wide">Zones</h2>
          <button onClick={() => setCreatingZone(!creatingZone)} className="text-xs text-brand-600 hover:text-brand-700">
            {creatingZone ? "× Cancel" : "+ New"}
          </button>
        </div>
        {creatingZone && <NewZoneForm onSaved={() => { setCreatingZone(false); loadZones(); }} />}
        {zones.length === 0 && <div className="text-slate-500 text-sm">No zones.</div>}
        {zones.map(z => (
          <button key={z.id} onClick={() => setActiveZone(z)}
            className={`w-full text-left bg-white border rounded-lg p-3 transition ${activeZone?.id === z.id ? "border-brand-500 ring-1 ring-brand-500" : "border-slate-200 hover:border-slate-300"}`}>
            <div className="flex items-center gap-2">
              <span className="w-3 h-3 rounded-full" style={{ background: z.color }} />
              <span className="font-medium text-slate-800">{z.name}</span>
            </div>
            <div className="text-xs text-slate-500 mt-1">
              {z.type} · {z.assignedSeats} of {z.assignedSeats + z.availableSeats} assigned
            </div>
          </button>
        ))}
      </div>

      <div className="lg:col-span-3">
        {err && <div className="mb-3 text-sm text-red-600">{err}</div>}
        {!activeZone && <div className="text-slate-500">Select a zone to view its seats.</div>}
        {activeZone && (
          <>
            <div className="flex justify-between items-center mb-3">
              <div>
                <h3 className="text-lg font-semibold text-slate-800">{activeZone.name}</h3>
                <p className="text-xs text-slate-500">{activeZone.type} · capacity {activeZone.capacity}</p>
              </div>
              <NewSeatForm zoneId={activeZone.id} onSaved={() => loadSeats(activeZone.id)} />
            </div>
            <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-6 gap-2">
              {seats.length === 0 && <div className="col-span-full text-slate-500 text-sm">No seats in this zone.</div>}
              {seats.map(s => (
                <div key={s.id}
                  className={`border rounded-md p-2 text-xs transition ${seatColor(s.status)}`}>
                  <div className="font-mono font-semibold text-slate-800">{s.code}</div>
                  {s.assigneeName && <div className="text-[10px] truncate" title={s.assigneeEmail ?? ""}>{s.assigneeName}</div>}
                  <div className="mt-1 flex flex-wrap gap-1">
                    {s.status === "AVAILABLE" && <button onClick={() => assignSeat(s)} className="text-[10px] bg-brand-600 text-white rounded px-1.5 py-0.5">Assign</button>}
                    {(s.status === "ASSIGNED" || s.status === "CHECKED_IN") && <button onClick={() => unassign(s)} className="text-[10px] border border-slate-300 rounded px-1.5 py-0.5">Unassign</button>}
                    {s.status === "ASSIGNED" && <button onClick={() => checkIn(s)} className="text-[10px] bg-emerald-600 text-white rounded px-1.5 py-0.5">Check in</button>}
                    {s.status !== "ASSIGNED" && s.status !== "CHECKED_IN" && (
                      <button onClick={() => toggleBlock(s)} className="text-[10px] border border-slate-300 rounded px-1.5 py-0.5">
                        {s.status === "BLOCKED" ? "Unblock" : "Block"}
                      </button>
                    )}
                  </div>
                </div>
              ))}
            </div>
          </>
        )}
      </div>
    </div>
  );
}

function seatColor(status: SeatStatus): string {
  switch (status) {
    case "AVAILABLE":  return "bg-white border-slate-200";
    case "ASSIGNED":   return "bg-amber-50 border-amber-300";
    case "CHECKED_IN": return "bg-emerald-50 border-emerald-300";
    case "BLOCKED":    return "bg-slate-200 border-slate-300";
    case "HELD":       return "bg-blue-50 border-blue-200";
    default: return "bg-white border-slate-200";
  }
}

function NewZoneForm({ onSaved }: { onSaved: () => void }) {
  const [name, setName] = useState(""); const [type, setType] = useState<ZoneType>("GENERAL");
  const [capacity, setCapacity] = useState<number | "">(0); const [color, setColor] = useState("#2563eb");
  const [err, setErr] = useState<string | null>(null);
  async function submit(e: FormEvent) {
    e.preventDefault();
    try { await zonesApi.create({ name, type, capacity: capacity === "" ? 0 : Number(capacity), color }); onSaved(); }
    catch (e) { setErr(errorMessage(e)); }
  }
  return (
    <form onSubmit={submit} className="bg-white border border-slate-200 rounded-lg p-3 space-y-2">
      <input required placeholder="Zone name" value={name} onChange={e => setName(e.target.value)} className="w-full border border-slate-300 rounded-md px-2 py-1 text-sm" />
      <div className="grid grid-cols-2 gap-2">
        <select value={type} onChange={e => setType(e.target.value as ZoneType)} className="border border-slate-300 rounded-md px-2 py-1 text-sm bg-white">
          {(["GENERAL", "VIP", "PRESS", "STAFF", "EXHIBITOR", "RESTRICTED"] as ZoneType[]).map(t => <option key={t}>{t}</option>)}
        </select>
        <input type="color" value={color} onChange={e => setColor(e.target.value)} className="h-8 w-full" />
      </div>
      <input type="number" placeholder="Capacity" value={capacity} onChange={e => setCapacity(e.target.value === "" ? "" : Number(e.target.value))} className="w-full border border-slate-300 rounded-md px-2 py-1 text-sm" />
      {err && <div className="text-xs text-red-600">{err}</div>}
      <button className="w-full bg-brand-600 hover:bg-brand-700 text-white text-xs rounded-md py-1.5">Create</button>
    </form>
  );
}

function NewSeatForm({ zoneId, onSaved }: { zoneId: number; onSaved: () => void }) {
  const [code, setCode] = useState(""); const [row, setRow] = useState(""); const [num, setNum] = useState("");
  const [err, setErr] = useState<string | null>(null);
  async function submit(e: FormEvent) {
    e.preventDefault();
    try { await seatsApi.create(zoneId, { code, rowLabel: row || undefined, seatNumber: num || undefined }); setCode(""); setRow(""); setNum(""); onSaved(); }
    catch (e) { setErr(errorMessage(e)); }
  }
  return (
    <form onSubmit={submit} className="flex flex-wrap gap-2 items-center">
      <input required placeholder="Code" value={code} onChange={e => setCode(e.target.value)} className="border border-slate-300 rounded-md px-2 py-1 text-xs w-24" />
      <input placeholder="Row" value={row} onChange={e => setRow(e.target.value)} className="border border-slate-300 rounded-md px-2 py-1 text-xs w-16" />
      <input placeholder="#" value={num} onChange={e => setNum(e.target.value)} className="border border-slate-300 rounded-md px-2 py-1 text-xs w-12" />
      <button className="bg-brand-600 hover:bg-brand-700 text-white text-xs rounded-md px-2 py-1">+ Seat</button>
      {err && <span className="text-xs text-red-600">{err}</span>}
    </form>
  );
}

function VipPanel() {
  const [list, setList] = useState<Vip[]>([]);
  const [creating, setCreating] = useState(false);
  const [draft, setDraft] = useState({
    userId: "" as number | "",
    tier: "GOLD" as Tier, hostName: "", hostEmail: "", specialRequests: "", dietary: "", notes: "",
  });
  const [err, setErr] = useState<string | null>(null);

  async function load() {
    try { setList(await vipsApi.list()); }
    catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { load(); }, []);

  async function save(e: FormEvent) {
    e.preventDefault();
    try {
      await vipsApi.upsert({
        userId: Number(draft.userId), tier: draft.tier,
        hostName: draft.hostName || undefined, hostEmail: draft.hostEmail || undefined,
        specialRequests: draft.specialRequests || undefined,
        dietary: draft.dietary || undefined, notes: draft.notes || undefined,
      });
      setCreating(false); setDraft({ userId: "", tier: "GOLD", hostName: "", hostEmail: "", specialRequests: "", dietary: "", notes: "" });
      load();
    } catch (e) { setErr(errorMessage(e)); }
  }

  async function remove(id: number) {
    if (!confirm("Remove VIP profile?")) return;
    try { await vipsApi.remove(id); load(); }
    catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <div>
      <div className="flex justify-end mb-3">
        <button onClick={() => setCreating(!creating)} className="bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-1.5">
          {creating ? "Cancel" : "+ Add VIP"}
        </button>
      </div>

      {creating && (
        <form onSubmit={save} className="bg-white border border-slate-200 rounded-lg p-4 mb-4 grid grid-cols-1 md:grid-cols-3 gap-2">
          <input required type="number" placeholder="User id" value={draft.userId} onChange={e => setDraft({ ...draft, userId: e.target.value === "" ? "" : Number(e.target.value) })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
          <select value={draft.tier} onChange={e => setDraft({ ...draft, tier: e.target.value as Tier })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm bg-white">
            <option>PLATINUM</option><option>GOLD</option><option>SILVER</option>
          </select>
          <input placeholder="Host name" value={draft.hostName} onChange={e => setDraft({ ...draft, hostName: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
          <input placeholder="Host email" value={draft.hostEmail} onChange={e => setDraft({ ...draft, hostEmail: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm md:col-span-2" />
          <input placeholder="Dietary" value={draft.dietary} onChange={e => setDraft({ ...draft, dietary: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
          <textarea rows={2} placeholder="Special requests" value={draft.specialRequests} onChange={e => setDraft({ ...draft, specialRequests: e.target.value })} className="md:col-span-3 border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
          <button className="md:col-span-3 bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-1.5">Save VIP profile</button>
        </form>
      )}

      {err && <div className="mb-3 text-sm text-red-600">{err}</div>}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
        {list.length === 0 && <div className="text-slate-500 col-span-full">No VIP profiles yet.</div>}
        {list.map(v => (
          <div key={v.id} className="bg-white border border-slate-200 rounded-lg p-4">
            <div className="flex justify-between items-start mb-1">
              <div>
                <div className="font-medium text-slate-800">{v.userName}</div>
                <div className="text-xs text-slate-500">{v.userEmail}</div>
              </div>
              <span className={`text-xs px-2 py-0.5 rounded-full border ${
                v.tier === "PLATINUM" ? "bg-purple-50 text-purple-700 border-purple-200" :
                v.tier === "GOLD" ? "bg-amber-50 text-amber-700 border-amber-200" :
                "bg-slate-50 text-slate-600 border-slate-200"
              }`}>{v.tier}</span>
            </div>
            {v.hostName && <p className="text-xs text-slate-600 mt-1">Host: {v.hostName}</p>}
            {v.dietary && <p className="text-xs text-slate-600">Dietary: {v.dietary}</p>}
            {v.specialRequests && <p className="text-xs text-slate-600 mt-1 italic">"{v.specialRequests}"</p>}
            <div className="mt-3 flex gap-2">
              <button onClick={() => remove(v.id)} className="text-xs text-red-600 hover:text-red-700">Remove</button>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
