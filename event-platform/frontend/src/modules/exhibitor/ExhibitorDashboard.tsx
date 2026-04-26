import { useEffect, useState } from "react";
import { boothApi, exhDocumentApi, exhibitorApi, passApi, paymentApi } from "./api";
import type { Booking, Booth, ExhDocument, ExhPass, Exhibitor, Payment } from "./types";
import { formatPrice } from "./types";
import { errorMessage } from "../common/api";

export default function ExhibitorDashboard() {
  const [tab, setTab] = useState<"profile" | "booths" | "bookings" | "documents" | "passes">("profile");
  const [exhibitor, setExhibitor] = useState<Exhibitor | null>(null);
  const [err, setErr] = useState<string | null>(null);

  useEffect(() => {
    exhibitorApi.me().then(setExhibitor).catch(e => setErr(errorMessage(e)));
  }, []);

  if (err) return <div className="p-6 text-red-600">{err}</div>;
  if (!exhibitor) return <div className="p-6 text-slate-500">Loading…</div>;

  return (
    <div className="max-w-6xl mx-auto px-6 py-8">
      <div className="flex justify-between items-start mb-6">
        <div>
          <h1 className="text-2xl font-semibold text-slate-800">Exhibitor portal</h1>
          <p className="text-sm text-slate-500">{exhibitor.companyName} · {exhibitor.contactEmail}</p>
        </div>
        <span className={`text-xs px-2 py-0.5 rounded-full border ${
          exhibitor.status === "APPROVED" ? "bg-emerald-50 text-emerald-700 border-emerald-200" :
          exhibitor.status === "REJECTED" ? "bg-red-50 text-red-700 border-red-200" :
          "bg-slate-50 text-slate-600 border-slate-200"
        }`}>{exhibitor.status}</span>
      </div>

      <div className="border-b border-slate-200 mb-6 flex gap-6 flex-wrap">
        {(["profile", "booths", "bookings", "documents", "passes"] as const).map(t => (
          <button key={t} onClick={() => setTab(t)}
            className={`pb-3 text-sm font-medium capitalize ${tab === t ? "text-brand-700 border-b-2 border-brand-600" : "text-slate-500"}`}>
            {t}
          </button>
        ))}
      </div>

      {tab === "profile" && <ProfileTab exhibitor={exhibitor} onChange={setExhibitor} />}
      {tab === "booths" && <BoothsTab exhibitor={exhibitor} />}
      {tab === "bookings" && <BookingsTab exhibitor={exhibitor} />}
      {tab === "documents" && <DocumentsTab exhibitor={exhibitor} />}
      {tab === "passes" && <PassesTab exhibitor={exhibitor} />}
    </div>
  );
}

function ProfileTab({ exhibitor, onChange }: { exhibitor: Exhibitor; onChange: (e: Exhibitor) => void }) {
  const [draft, setDraft] = useState({
    companyName: exhibitor.companyName,
    contactEmail: exhibitor.contactEmail,
    contactPhone: exhibitor.contactPhone ?? "",
    website: exhibitor.website ?? "",
    logoUrl: exhibitor.logoUrl ?? "",
    description: exhibitor.description ?? "",
  });
  const [err, setErr] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  async function save() {
    setSaving(true); setErr(null);
    try { onChange(await exhibitorApi.updateMe(draft)); }
    catch (e) { setErr(errorMessage(e)); }
    finally { setSaving(false); }
  }

  return (
    <div className="bg-white border border-slate-200 rounded-lg p-5 max-w-2xl space-y-4">
      <Field label="Company name"><input className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm" value={draft.companyName} onChange={e => setDraft({ ...draft, companyName: e.target.value })} /></Field>
      <div className="grid grid-cols-2 gap-3">
        <Field label="Contact email"><input className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm" value={draft.contactEmail} onChange={e => setDraft({ ...draft, contactEmail: e.target.value })} /></Field>
        <Field label="Phone"><input className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm" value={draft.contactPhone} onChange={e => setDraft({ ...draft, contactPhone: e.target.value })} /></Field>
      </div>
      <Field label="Website"><input className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm" value={draft.website} onChange={e => setDraft({ ...draft, website: e.target.value })} /></Field>
      <Field label="Logo URL"><input className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm" value={draft.logoUrl} onChange={e => setDraft({ ...draft, logoUrl: e.target.value })} /></Field>
      <Field label="Description"><textarea rows={3} className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm" value={draft.description} onChange={e => setDraft({ ...draft, description: e.target.value })} /></Field>
      {err && <div className="text-sm text-red-600">{err}</div>}
      <button onClick={save} disabled={saving} className="bg-brand-600 hover:bg-brand-700 disabled:opacity-50 text-white text-sm rounded-md px-4 py-2">
        {saving ? "Saving…" : "Save profile"}
      </button>
    </div>
  );
}

function BoothsTab({ exhibitor }: { exhibitor: Exhibitor }) {
  const [booths, setBooths] = useState<Booth[]>([]);
  const [err, setErr] = useState<string | null>(null);

  async function load() {
    try { setBooths(await boothApi.available()); }
    catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { load(); }, []);

  async function book(boothId: number) {
    if (!confirm("Reserve this booth?")) return;
    try {
      await boothApi.book(boothId);
      alert("Booth reserved! Pay now from the Bookings tab.");
      load();
    } catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <div>
      <h2 className="text-sm font-medium text-slate-600 uppercase tracking-wide mb-3">Available booths · Org #{exhibitor.organizationId}</h2>
      {err && <div className="mb-3 text-sm text-red-600">{err}</div>}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
        {booths.length === 0 && <div className="text-slate-500 col-span-full">No booths available.</div>}
        {booths.map(b => (
          <div key={b.id} className="bg-white rounded-lg border border-slate-200 p-4">
            <div className="flex items-start justify-between mb-2">
              <div>
                <div className="font-mono font-semibold text-slate-800">{b.code}</div>
                <div className="text-xs text-slate-500">{b.zone} {b.sizeSqm && `· ${b.sizeSqm} sqm`}</div>
              </div>
              <div className="font-semibold text-slate-800">{formatPrice(b.priceCents, b.currency)}</div>
            </div>
            <button onClick={() => book(b.id)} className="w-full bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md py-1.5 mt-2">
              Reserve
            </button>
          </div>
        ))}
      </div>
    </div>
  );
}

function BookingsTab({ exhibitor }: { exhibitor: Exhibitor }) {
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [paymentsByBooking, setPaymentsByBooking] = useState<Record<number, Payment[]>>({});
  const [err, setErr] = useState<string | null>(null);

  async function load() {
    try {
      const list = await boothApi.bookingsForExhibitor(exhibitor.id);
      setBookings(list);
      const map: Record<number, Payment[]> = {};
      for (const b of list) {
        map[b.id] = await paymentApi.forBooking(b.id);
      }
      setPaymentsByBooking(map);
    } catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { load(); }, [exhibitor.id]);

  async function payNow(b: Booking) {
    try {
      const intent = await paymentApi.intent(b.id);
      // Mock capture flow — in production this is the PSP redirect
      await paymentApi.capture(intent.id);
      load();
    } catch (e) { setErr(errorMessage(e)); }
  }

  async function cancel(id: number) {
    if (!confirm("Cancel this booking?")) return;
    try { await boothApi.cancelBooking(id); load(); }
    catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <div>
      <h2 className="text-sm font-medium text-slate-600 uppercase tracking-wide mb-3">My bookings</h2>
      {err && <div className="mb-3 text-sm text-red-600">{err}</div>}
      {bookings.length === 0 && <div className="text-slate-500">No bookings yet.</div>}
      <div className="space-y-3">
        {bookings.map(b => (
          <div key={b.id} className="bg-white rounded-lg border border-slate-200 p-4">
            <div className="flex justify-between items-start gap-4">
              <div>
                <div className="text-sm font-mono font-semibold text-slate-800">Booth {b.boothCode}</div>
                <div className="text-xs text-slate-500">Booking #{b.id} · {new Date(b.createdAt).toLocaleString()}</div>
                <div className="text-sm text-slate-700 mt-1">{formatPrice(b.priceCents, b.currency)}</div>
              </div>
              <span className={`text-xs px-2 py-0.5 rounded-full border ${
                b.status === "PAID" ? "bg-emerald-50 text-emerald-700 border-emerald-200" :
                b.status === "RESERVED" ? "bg-amber-50 text-amber-700 border-amber-200" :
                "bg-slate-50 text-slate-600 border-slate-200"
              }`}>{b.status}</span>
            </div>
            <div className="flex gap-2 mt-3">
              {b.status === "RESERVED" && (
                <>
                  <button onClick={() => payNow(b)} className="text-sm bg-brand-600 hover:bg-brand-700 text-white rounded-md px-3 py-1.5">Pay (mock)</button>
                  <button onClick={() => cancel(b.id)} className="text-sm border border-slate-300 hover:border-slate-400 rounded-md px-3 py-1.5">Cancel</button>
                </>
              )}
            </div>
            {(paymentsByBooking[b.id] ?? []).length > 0 && (
              <div className="mt-3 pt-3 border-t border-slate-100 text-xs text-slate-600">
                {paymentsByBooking[b.id].map(p => (
                  <div key={p.id} className="flex justify-between">
                    <span>Payment #{p.id} · {p.provider} · {p.providerRef}</span>
                    <span>{p.status}{p.capturedAt && ` @ ${new Date(p.capturedAt).toLocaleString()}`}</span>
                  </div>
                ))}
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}

function DocumentsTab({ exhibitor }: { exhibitor: Exhibitor }) {
  const [docs, setDocs] = useState<ExhDocument[]>([]);
  const [name, setName] = useState(""); const [url, setUrl] = useState(""); const [docType, setDocType] = useState("");
  const [err, setErr] = useState<string | null>(null);

  async function load() {
    try { setDocs(await exhDocumentApi.list(exhibitor.id)); }
    catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { load(); }, [exhibitor.id]);

  async function upload() {
    if (!name || !url) return;
    try {
      await exhDocumentApi.upload(exhibitor.id, { name, url, docType: docType || undefined });
      setName(""); setUrl(""); setDocType(""); load();
    } catch (e) { setErr(errorMessage(e)); }
  }

  async function remove(id: number) {
    if (!confirm("Delete this document?")) return;
    try { await exhDocumentApi.remove(id); load(); }
    catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <div>
      <h2 className="text-sm font-medium text-slate-600 uppercase tracking-wide mb-3">Documents</h2>
      <div className="bg-white border border-slate-200 rounded-lg p-4 mb-4">
        <p className="text-xs text-slate-500 mb-3">Paste a public URL (uploaded to S3, GCS, etc.) and a friendly name. Admins will review.</p>
        <div className="grid grid-cols-1 md:grid-cols-4 gap-2">
          <input placeholder="Document name" value={name} onChange={e => setName(e.target.value)} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
          <input placeholder="URL" value={url} onChange={e => setUrl(e.target.value)} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm md:col-span-2" />
          <input placeholder="Type (e.g. CONTRACT, INSURANCE)" value={docType} onChange={e => setDocType(e.target.value)} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
        </div>
        <button onClick={upload} className="mt-3 bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-1.5">Upload</button>
      </div>
      {err && <div className="text-sm text-red-600 mb-3">{err}</div>}
      <div className="space-y-2">
        {docs.length === 0 && <div className="text-slate-500">No documents uploaded.</div>}
        {docs.map(d => (
          <div key={d.id} className="bg-white border border-slate-200 rounded-lg p-3 flex justify-between items-center">
            <div>
              <a href={d.url} target="_blank" rel="noreferrer" className="text-sm font-medium text-slate-800 hover:text-brand-700">{d.name}</a>
              <div className="text-xs text-slate-500">{d.docType ?? "—"} · uploaded {new Date(d.uploadedAt).toLocaleString()}</div>
              {d.notes && <div className="text-xs text-slate-600 mt-1 italic">"{d.notes}"</div>}
            </div>
            <div className="flex items-center gap-2">
              <span className={`text-xs px-2 py-0.5 rounded-full border ${
                d.status === "APPROVED" ? "bg-emerald-50 text-emerald-700 border-emerald-200" :
                d.status === "REJECTED" ? "bg-red-50 text-red-700 border-red-200" :
                "bg-slate-50 text-slate-600 border-slate-200"
              }`}>{d.status}</span>
              <button onClick={() => remove(d.id)} className="text-xs text-red-600 hover:text-red-700">Delete</button>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}

function PassesTab({ exhibitor }: { exhibitor: Exhibitor }) {
  const [passes, setPasses] = useState<ExhPass[]>([]);
  const [holderName, setHolderName] = useState(""); const [holderEmail, setHolderEmail] = useState(""); const [role, setRole] = useState("STAFF");
  const [err, setErr] = useState<string | null>(null);

  async function load() {
    try { setPasses(await passApi.list(exhibitor.id)); }
    catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { load(); }, [exhibitor.id]);

  async function issue() {
    if (!holderName) return;
    try {
      await passApi.issue(exhibitor.id, { holderName, holderEmail: holderEmail || undefined, role });
      setHolderName(""); setHolderEmail(""); setRole("STAFF"); load();
    } catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <div>
      <h2 className="text-sm font-medium text-slate-600 uppercase tracking-wide mb-3">Passes</h2>
      <div className="bg-white border border-slate-200 rounded-lg p-4 mb-4">
        <p className="text-xs text-slate-500 mb-3">Issue a QR pass for each person attending on behalf of your company.</p>
        <div className="grid grid-cols-1 md:grid-cols-3 gap-2">
          <input placeholder="Holder name" value={holderName} onChange={e => setHolderName(e.target.value)} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
          <input placeholder="Holder email (optional)" value={holderEmail} onChange={e => setHolderEmail(e.target.value)} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
          <select value={role} onChange={e => setRole(e.target.value)} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm bg-white">
            <option>STAFF</option><option>OWNER</option><option>VIP</option>
          </select>
        </div>
        <button onClick={issue} className="mt-3 bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-1.5">Issue pass</button>
      </div>
      {err && <div className="text-sm text-red-600 mb-3">{err}</div>}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
        {passes.length === 0 && <div className="text-slate-500 col-span-full">No passes issued yet.</div>}
        {passes.map(p => (
          <div key={p.id} className="bg-white border border-slate-200 rounded-lg p-4 flex flex-col items-center">
            <img src={p.qrImageUrl} alt="QR" className="w-40 h-40 mb-3" />
            <div className="text-center">
              <div className="font-medium text-slate-800">{p.holderName}</div>
              <div className="text-xs text-slate-500">{p.role}{p.holderEmail && ` · ${p.holderEmail}`}</div>
              <div className="font-mono text-[10px] text-slate-400 break-all mt-2">{p.qrToken}</div>
            </div>
            {p.revoked && <span className="mt-2 text-xs px-2 py-0.5 bg-red-50 text-red-700 border border-red-200 rounded-full">REVOKED</span>}
          </div>
        ))}
      </div>
    </div>
  );
}

function Field({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <div>
      <div className="text-xs uppercase tracking-wide text-slate-500 mb-1">{label}</div>
      <div>{children}</div>
    </div>
  );
}
