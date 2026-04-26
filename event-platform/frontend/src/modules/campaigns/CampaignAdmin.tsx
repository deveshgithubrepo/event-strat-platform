import { FormEvent, useEffect, useState } from "react";
import { campaignsApi, notificationsApi } from "./api";
import type { Audience, Campaign, Channel, NotificationLog } from "./api";
import { errorMessage } from "../common/api";

export default function CampaignAdmin() {
  const [tab, setTab] = useState<"campaigns" | "outbox">("campaigns");
  return (
    <div className="max-w-6xl mx-auto px-6 py-8">
      <h1 className="text-2xl font-semibold text-slate-800 mb-6">Campaigns</h1>
      <div className="border-b border-slate-200 mb-6 flex gap-6">
        {(["campaigns", "outbox"] as const).map(t => (
          <button key={t} onClick={() => setTab(t)}
            className={`pb-3 text-sm font-medium capitalize ${tab === t ? "text-brand-700 border-b-2 border-brand-600" : "text-slate-500"}`}>
            {t === "outbox" ? "Notification log" : t}
          </button>
        ))}
      </div>
      {tab === "campaigns" ? <CampaignList /> : <Outbox />}
    </div>
  );
}

function CampaignList() {
  const [list, setList] = useState<Campaign[]>([]);
  const [active, setActive] = useState<Campaign | null>(null);
  const [creating, setCreating] = useState(false);
  const [err, setErr] = useState<string | null>(null);

  async function load() {
    try { setList(await campaignsApi.list()); }
    catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { load(); }, []);

  async function send(c: Campaign) {
    if (!confirm(`Send campaign "${c.name}" now?`)) return;
    try {
      const result = await campaignsApi.send(c.id);
      alert(`Done — sent ${result.sent}, failed ${result.failed}, skipped ${result.skipped}`);
      load();
    } catch (e) { setErr(errorMessage(e)); }
  }

  async function remove(id: number) {
    if (!confirm("Delete this campaign?")) return;
    try { await campaignsApi.remove(id); load(); }
    catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
      <div className="lg:col-span-2">
        <div className="flex justify-end mb-3">
          <button onClick={() => { setCreating(!creating); setActive(null); }}
            className="bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-1.5">
            {creating ? "Cancel" : "+ New campaign"}
          </button>
        </div>
        {creating && <CampaignForm onCancel={() => setCreating(false)} onSaved={() => { setCreating(false); load(); }} />}

        {err && <div className="mb-3 text-sm text-red-600">{err}</div>}
        <div className="space-y-2">
          {list.length === 0 && <div className="text-slate-500">No campaigns yet.</div>}
          {list.map(c => (
            <div key={c.id} onClick={() => { setActive(c); setCreating(false); }}
              className={`bg-white border rounded-lg p-4 cursor-pointer transition ${active?.id === c.id ? "border-brand-500 ring-1 ring-brand-500" : "border-slate-200 hover:border-slate-300"}`}>
              <div className="flex justify-between items-start gap-3">
                <div>
                  <div className="font-medium text-slate-800">{c.name}</div>
                  <div className="text-xs text-slate-500">{c.channel} · {c.audience}{c.subject && ` · ${c.subject}`}</div>
                </div>
                <span className={`text-xs px-2 py-0.5 rounded-full border ${
                  c.status === "SENT" ? "bg-emerald-50 text-emerald-700 border-emerald-200" :
                  c.status === "FAILED" ? "bg-red-50 text-red-700 border-red-200" :
                  c.status === "SCHEDULED" ? "bg-amber-50 text-amber-700 border-amber-200" :
                  "bg-slate-50 text-slate-600 border-slate-200"
                }`}>{c.status}</span>
              </div>
              {(c.sentCount > 0 || c.failedCount > 0) && (
                <div className="text-xs text-slate-500 mt-2">
                  Sent {c.sentCount} · Failed {c.failedCount}
                </div>
              )}
            </div>
          ))}
        </div>
      </div>
      <aside>
        <div className="bg-white border border-slate-200 rounded-lg p-4 sticky top-6">
          {!active && !creating && <div className="text-sm text-slate-500">Select a campaign to preview, edit, or send.</div>}
          {active && <CampaignDetail key={active.id} campaign={active} onSend={() => send(active)} onDelete={() => remove(active.id)} onChanged={load} />}
        </div>
      </aside>
    </div>
  );
}

function CampaignDetail({ campaign, onSend, onDelete, onChanged }: { campaign: Campaign; onSend: () => void; onDelete: () => void; onChanged: () => void }) {
  return (
    <div className="space-y-3 text-sm">
      <div>
        <h3 className="font-semibold text-slate-800">{campaign.name}</h3>
        <p className="text-xs text-slate-500">{campaign.channel} · {campaign.audience} · {campaign.status}</p>
      </div>
      {campaign.subject && (
        <div>
          <div className="text-xs uppercase tracking-wide text-slate-500 mb-1">Subject</div>
          <div className="text-slate-800">{campaign.subject}</div>
        </div>
      )}
      {campaign.body && (
        <div>
          <div className="text-xs uppercase tracking-wide text-slate-500 mb-1">Body</div>
          <pre className="text-slate-700 whitespace-pre-wrap bg-slate-50 border border-slate-200 rounded-md p-2 text-xs">{campaign.body}</pre>
        </div>
      )}
      <div className="text-xs text-slate-500">
        Created {new Date(campaign.createdAt).toLocaleString()}
        {campaign.sentAt && ` · Sent ${new Date(campaign.sentAt).toLocaleString()}`}
      </div>
      <div className="border-t pt-3 flex gap-2">
        {campaign.status !== "SENT" && (
          <button onClick={onSend} className="flex-1 bg-emerald-600 hover:bg-emerald-700 text-white text-xs rounded-md py-1.5">Send now</button>
        )}
        <button onClick={onDelete} className="text-xs border border-red-200 text-red-700 hover:border-red-300 rounded-md px-2 py-1.5">Delete</button>
      </div>
      <CampaignEditForm campaign={campaign} onSaved={onChanged} />
    </div>
  );
}

function CampaignEditForm({ campaign, onSaved }: { campaign: Campaign; onSaved: () => void }) {
  const [draft, setDraft] = useState({
    name: campaign.name, subject: campaign.subject ?? "", body: campaign.body ?? "",
    channel: campaign.channel as Channel, audience: campaign.audience as Audience,
  });
  const [err, setErr] = useState<string | null>(null);
  async function save() {
    try {
      await campaignsApi.update(campaign.id, draft);
      onSaved();
    } catch (e) { setErr(errorMessage(e)); }
  }
  return (
    <div className="border-t pt-3 space-y-2 text-xs">
      <div className="text-xs uppercase tracking-wide text-slate-500">Edit</div>
      <input className="w-full border border-slate-300 rounded-md px-2 py-1" value={draft.name} onChange={e => setDraft({ ...draft, name: e.target.value })} />
      <div className="grid grid-cols-2 gap-2">
        <select value={draft.channel} onChange={e => setDraft({ ...draft, channel: e.target.value as Channel })} className="border border-slate-300 rounded-md px-2 py-1 bg-white">
          {(["EMAIL", "SMS", "PUSH", "IN_APP"] as Channel[]).map(c => <option key={c}>{c}</option>)}
        </select>
        <select value={draft.audience} onChange={e => setDraft({ ...draft, audience: e.target.value as Audience })} className="border border-slate-300 rounded-md px-2 py-1 bg-white">
          {(["ALL", "ATTENDEES", "EXHIBITORS", "SPEAKERS", "VIPS", "STAFF"] as Audience[]).map(a => <option key={a}>{a}</option>)}
        </select>
      </div>
      <input className="w-full border border-slate-300 rounded-md px-2 py-1" placeholder="Subject" value={draft.subject} onChange={e => setDraft({ ...draft, subject: e.target.value })} />
      <textarea rows={4} className="w-full border border-slate-300 rounded-md px-2 py-1 font-mono text-xs" value={draft.body} onChange={e => setDraft({ ...draft, body: e.target.value })} />
      {err && <div className="text-red-600">{err}</div>}
      <button onClick={save} className="w-full bg-brand-600 hover:bg-brand-700 text-white rounded-md py-1.5">Save</button>
    </div>
  );
}

function CampaignForm({ onCancel, onSaved }: { onCancel: () => void; onSaved: () => void }) {
  const [draft, setDraft] = useState({
    name: "", channel: "EMAIL" as Channel, audience: "ALL" as Audience,
    subject: "", body: "", scheduledAt: "",
  });
  const [err, setErr] = useState<string | null>(null);
  async function submit(e: FormEvent) {
    e.preventDefault();
    try {
      await campaignsApi.create({
        name: draft.name, channel: draft.channel, audience: draft.audience,
        subject: draft.subject || undefined, body: draft.body || undefined,
        scheduledAt: draft.scheduledAt ? new Date(draft.scheduledAt).toISOString() : undefined,
      });
      onSaved();
    } catch (e) { setErr(errorMessage(e)); }
  }
  return (
    <form onSubmit={submit} className="bg-white border border-slate-200 rounded-lg p-4 mb-4 space-y-3">
      <input required placeholder="Campaign name" value={draft.name} onChange={e => setDraft({ ...draft, name: e.target.value })} className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
      <div className="grid grid-cols-2 gap-2">
        <select value={draft.channel} onChange={e => setDraft({ ...draft, channel: e.target.value as Channel })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm bg-white">
          {(["EMAIL", "SMS", "PUSH", "IN_APP"] as Channel[]).map(c => <option key={c}>{c}</option>)}
        </select>
        <select value={draft.audience} onChange={e => setDraft({ ...draft, audience: e.target.value as Audience })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm bg-white">
          {(["ALL", "ATTENDEES", "EXHIBITORS", "SPEAKERS", "VIPS", "STAFF"] as Audience[]).map(a => <option key={a}>{a}</option>)}
        </select>
      </div>
      <input placeholder="Subject" value={draft.subject} onChange={e => setDraft({ ...draft, subject: e.target.value })} className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
      <textarea placeholder="Body — supports {{firstName}} {{lastName}} {{email}} {{name}} tokens" rows={5} value={draft.body} onChange={e => setDraft({ ...draft, body: e.target.value })} className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm font-mono" />
      <div>
        <div className="text-xs uppercase tracking-wide text-slate-500 mb-1">Schedule (optional)</div>
        <input type="datetime-local" value={draft.scheduledAt} onChange={e => setDraft({ ...draft, scheduledAt: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
      </div>
      {err && <div className="text-sm text-red-600">{err}</div>}
      <div className="flex gap-2">
        <button className="bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-1.5">Create</button>
        <button type="button" onClick={onCancel} className="border border-slate-300 hover:border-slate-400 rounded-md text-sm px-3 py-1.5">Cancel</button>
      </div>
    </form>
  );
}

function Outbox() {
  const [list, setList] = useState<NotificationLog[]>([]);
  const [err, setErr] = useState<string | null>(null);
  useEffect(() => { notificationsApi.list().then(setList).catch(e => setErr(errorMessage(e))); }, []);
  return (
    <div>
      {err && <div className="mb-3 text-sm text-red-600">{err}</div>}
      <div className="bg-white border border-slate-200 rounded-lg overflow-x-auto">
        <table className="w-full text-sm">
          <thead className="text-xs uppercase tracking-wide text-slate-500 bg-slate-50">
            <tr>
              <th className="text-left py-2 px-3">Sent</th>
              <th className="text-left py-2 px-3">Channel</th>
              <th className="text-left py-2 px-3">Recipient</th>
              <th className="text-left py-2 px-3">Subject</th>
              <th className="text-left py-2 px-3">Related</th>
              <th className="text-left py-2 px-3">Status</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {list.length === 0 && <tr><td colSpan={6} className="px-3 py-6 text-slate-500">No notifications yet — send a campaign or trigger any workflow that emails users.</td></tr>}
            {list.map(n => (
              <tr key={n.id}>
                <td className="px-3 py-2 text-slate-600 text-xs">{new Date(n.sentAt ?? n.createdAt).toLocaleString()}</td>
                <td className="px-3 py-2"><span className="text-xs px-2 py-0.5 rounded-full border border-slate-200 bg-slate-50">{n.channel}</span></td>
                <td className="px-3 py-2 font-mono text-xs">{n.recipient}</td>
                <td className="px-3 py-2 text-slate-700">{n.subject ?? "—"}</td>
                <td className="px-3 py-2 text-xs text-slate-500">{n.relatedType ? `${n.relatedType} #${n.relatedId}` : "—"}</td>
                <td className="px-3 py-2">
                  <span className={`text-xs px-2 py-0.5 rounded-full border ${
                    n.status === "SENT" ? "bg-emerald-50 text-emerald-700 border-emerald-200" :
                    n.status === "FAILED" ? "bg-red-50 text-red-700 border-red-200" :
                    "bg-slate-50 text-slate-600 border-slate-200"
                  }`}>{n.status}</span>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
