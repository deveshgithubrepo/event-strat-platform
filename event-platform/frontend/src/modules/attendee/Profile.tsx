import { FormEvent, useEffect, useState } from "react";
import { attendeeApi } from "./api";
import type { AttendeeProfile } from "./types";
import { errorMessage } from "../common/api";

export default function Profile() {
  const [profile, setProfile] = useState<AttendeeProfile | null>(null);
  const [draft, setDraft] = useState({
    headline: "", company: "", roleTitle: "", location: "",
    interests: "", lookingFor: "", allowNetworking: true,
  });
  const [err, setErr] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [saved, setSaved] = useState(false);

  useEffect(() => {
    attendeeApi.me().then(p => {
      setProfile(p);
      setDraft({
        headline: p.headline ?? "", company: p.company ?? "",
        roleTitle: p.roleTitle ?? "", location: p.location ?? "",
        interests: p.interests.join(", "),
        lookingFor: p.lookingFor.join(", "),
        allowNetworking: p.allowNetworking,
      });
    }).catch(e => setErr(errorMessage(e)));
  }, []);

  async function save(e: FormEvent) {
    e.preventDefault();
    setSaving(true); setErr(null); setSaved(false);
    try {
      const updated = await attendeeApi.update({
        ...draft,
        interests: draft.interests.split(",").map(s => s.trim()).filter(Boolean),
        lookingFor: draft.lookingFor.split(",").map(s => s.trim()).filter(Boolean),
      } as Partial<AttendeeProfile>);
      setProfile(updated);
      setSaved(true);
    } catch (e) { setErr(errorMessage(e)); }
    finally { setSaving(false); }
  }

  if (!profile) return <div className="text-sm text-slate-500">Loading…</div>;

  return (
    <form onSubmit={save} className="space-y-4">
      <h2 className="text-sm font-medium text-slate-600 uppercase tracking-wide">My profile</h2>
      <div className="bg-white rounded-xl border border-slate-200 p-4 space-y-3">
        <Field label="Email"><div className="text-sm font-mono text-slate-700">{profile.email}</div></Field>
        <Field label="Headline">
          <input className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm" placeholder="e.g. Senior Engineer at Acme"
            value={draft.headline} onChange={e => setDraft({ ...draft, headline: e.target.value })} />
        </Field>
        <div className="grid grid-cols-2 gap-2">
          <Field label="Role">
            <input className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm" value={draft.roleTitle} onChange={e => setDraft({ ...draft, roleTitle: e.target.value })} />
          </Field>
          <Field label="Company">
            <input className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm" value={draft.company} onChange={e => setDraft({ ...draft, company: e.target.value })} />
          </Field>
        </div>
        <Field label="Location">
          <input className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm" value={draft.location} onChange={e => setDraft({ ...draft, location: e.target.value })} />
        </Field>
        <Field label="Interests (comma-separated)">
          <input className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm" placeholder="kubernetes, observability, design"
            value={draft.interests} onChange={e => setDraft({ ...draft, interests: e.target.value })} />
        </Field>
        <Field label="Looking for (comma-separated)">
          <input className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm" placeholder="hiring, advice, partnerships"
            value={draft.lookingFor} onChange={e => setDraft({ ...draft, lookingFor: e.target.value })} />
        </Field>
        <label className="flex items-center gap-2 text-sm text-slate-700">
          <input type="checkbox" checked={draft.allowNetworking} onChange={e => setDraft({ ...draft, allowNetworking: e.target.checked })} />
          Discoverable in the attendee directory
        </label>
      </div>

      {err && <div className="text-sm text-red-600">{err}</div>}
      {saved && <div className="text-sm text-emerald-700">Saved.</div>}
      <button disabled={saving} className="w-full bg-brand-600 hover:bg-brand-700 disabled:opacity-50 text-white text-sm rounded-md py-2.5">
        {saving ? "Saving…" : "Save profile"}
      </button>
    </form>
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
