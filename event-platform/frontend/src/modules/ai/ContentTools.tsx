import { FormEvent, useState } from "react";
import { aiApi } from "./api";
import { errorMessage } from "../common/api";

export default function ContentTools() {
  const [tab, setTab] = useState<"email" | "session" | "bio">("email");
  return (
    <div className="max-w-3xl mx-auto px-6 py-6">
      <h1 className="text-2xl font-semibold text-slate-800 mb-1">AI content tools</h1>
      <p className="text-sm text-slate-500 mb-6">
        Generate campaign emails, session descriptions, and speaker bios. Powered by your configured LLM provider.
      </p>
      <div className="border-b border-slate-200 mb-6 flex gap-6">
        {(["email", "session", "bio"] as const).map(t => (
          <button key={t} onClick={() => setTab(t)}
            className={`pb-3 text-sm font-medium capitalize ${tab === t ? "text-brand-700 border-b-2 border-brand-600" : "text-slate-500"}`}>
            {t === "email" ? "Email" : t === "session" ? "Session description" : "Speaker bio"}
          </button>
        ))}
      </div>
      {tab === "email" && <EmailTool />}
      {tab === "session" && <SessionTool />}
      {tab === "bio" && <BioTool />}
    </div>
  );
}

function EmailTool() {
  const [draft, setDraft] = useState({ purpose: "", audience: "", tone: "warm, professional", keyPoints: "" });
  const [out, setOut] = useState<{ subject: string; body: string } | null>(null);
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);

  async function go(e: FormEvent) {
    e.preventDefault();
    setBusy(true); setErr(null); setOut(null);
    try { setOut(await aiApi.generateEmail(draft)); }
    catch (e) { setErr(errorMessage(e)); }
    finally { setBusy(false); }
  }

  return (
    <form onSubmit={go} className="space-y-3">
      <Field label="Purpose"><input required value={draft.purpose} onChange={e => setDraft({ ...draft, purpose: e.target.value })} placeholder="e.g. announce keynote speakers" className="w-full border border-slate-300 rounded-md px-3 py-2 text-sm" /></Field>
      <div className="grid grid-cols-2 gap-2">
        <Field label="Audience"><input value={draft.audience} onChange={e => setDraft({ ...draft, audience: e.target.value })} placeholder="registered attendees" className="w-full border border-slate-300 rounded-md px-3 py-2 text-sm" /></Field>
        <Field label="Tone"><input value={draft.tone} onChange={e => setDraft({ ...draft, tone: e.target.value })} className="w-full border border-slate-300 rounded-md px-3 py-2 text-sm" /></Field>
      </div>
      <Field label="Key points"><textarea rows={4} value={draft.keyPoints} onChange={e => setDraft({ ...draft, keyPoints: e.target.value })} placeholder="bullet the things to mention" className="w-full border border-slate-300 rounded-md px-3 py-2 text-sm" /></Field>
      {err && <div className="text-sm text-red-600">{err}</div>}
      <button disabled={busy} className="bg-brand-600 hover:bg-brand-700 disabled:opacity-50 text-white text-sm rounded-md px-4 py-2">
        {busy ? "Generating…" : "Generate email"}
      </button>

      {out && (
        <div className="bg-white border border-slate-200 rounded-xl p-4 mt-4 space-y-3">
          <div>
            <div className="text-xs uppercase tracking-wide text-slate-500 mb-1">Subject</div>
            <div className="text-sm font-medium text-slate-800">{out.subject}</div>
          </div>
          <div>
            <div className="text-xs uppercase tracking-wide text-slate-500 mb-1">Body</div>
            <pre className="text-sm text-slate-700 whitespace-pre-wrap">{out.body}</pre>
          </div>
          <button type="button" onClick={() => navigator.clipboard.writeText(`${out.subject}\n\n${out.body}`)}
            className="text-xs text-brand-600 hover:text-brand-700">Copy to clipboard</button>
        </div>
      )}
    </form>
  );
}

function SessionTool() {
  const [draft, setDraft] = useState({ title: "", track: "", speakerNames: "", draftText: "" });
  const [out, setOut] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  async function go(e: FormEvent) {
    e.preventDefault();
    setBusy(true); setErr(null); setOut(null);
    try {
      const r = await aiApi.generateSession({
        title: draft.title, track: draft.track || undefined,
        speakerNames: draft.speakerNames || undefined, draft: draft.draftText || undefined,
      });
      setOut(r.text);
    } catch (e) { setErr(errorMessage(e)); }
    finally { setBusy(false); }
  }
  return (
    <form onSubmit={go} className="space-y-3">
      <Field label="Title"><input required value={draft.title} onChange={e => setDraft({ ...draft, title: e.target.value })} className="w-full border border-slate-300 rounded-md px-3 py-2 text-sm" /></Field>
      <div className="grid grid-cols-2 gap-2">
        <Field label="Track"><input value={draft.track} onChange={e => setDraft({ ...draft, track: e.target.value })} className="w-full border border-slate-300 rounded-md px-3 py-2 text-sm" /></Field>
        <Field label="Speakers"><input value={draft.speakerNames} onChange={e => setDraft({ ...draft, speakerNames: e.target.value })} className="w-full border border-slate-300 rounded-md px-3 py-2 text-sm" /></Field>
      </div>
      <Field label="Optional draft"><textarea rows={3} value={draft.draftText} onChange={e => setDraft({ ...draft, draftText: e.target.value })} className="w-full border border-slate-300 rounded-md px-3 py-2 text-sm" /></Field>
      {err && <div className="text-sm text-red-600">{err}</div>}
      <button disabled={busy} className="bg-brand-600 hover:bg-brand-700 disabled:opacity-50 text-white text-sm rounded-md px-4 py-2">
        {busy ? "Generating…" : "Polish description"}
      </button>
      {out && (
        <div className="bg-white border border-slate-200 rounded-xl p-4 mt-4">
          <pre className="text-sm text-slate-700 whitespace-pre-wrap">{out}</pre>
          <button type="button" onClick={() => navigator.clipboard.writeText(out)} className="mt-2 text-xs text-brand-600 hover:text-brand-700">Copy</button>
        </div>
      )}
    </form>
  );
}

function BioTool() {
  const [draft, setDraft] = useState({ name: "", roleTitle: "", company: "", highlights: "" });
  const [out, setOut] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  async function go(e: FormEvent) {
    e.preventDefault();
    setBusy(true); setErr(null); setOut(null);
    try {
      const r = await aiApi.generateBio({
        name: draft.name, roleTitle: draft.roleTitle || undefined,
        company: draft.company || undefined, highlights: draft.highlights || undefined,
      });
      setOut(r.text);
    } catch (e) { setErr(errorMessage(e)); }
    finally { setBusy(false); }
  }
  return (
    <form onSubmit={go} className="space-y-3">
      <Field label="Name"><input required value={draft.name} onChange={e => setDraft({ ...draft, name: e.target.value })} className="w-full border border-slate-300 rounded-md px-3 py-2 text-sm" /></Field>
      <div className="grid grid-cols-2 gap-2">
        <Field label="Role"><input value={draft.roleTitle} onChange={e => setDraft({ ...draft, roleTitle: e.target.value })} className="w-full border border-slate-300 rounded-md px-3 py-2 text-sm" /></Field>
        <Field label="Company"><input value={draft.company} onChange={e => setDraft({ ...draft, company: e.target.value })} className="w-full border border-slate-300 rounded-md px-3 py-2 text-sm" /></Field>
      </div>
      <Field label="Highlights"><textarea rows={4} value={draft.highlights} onChange={e => setDraft({ ...draft, highlights: e.target.value })} placeholder="career highlights, achievements" className="w-full border border-slate-300 rounded-md px-3 py-2 text-sm" /></Field>
      {err && <div className="text-sm text-red-600">{err}</div>}
      <button disabled={busy} className="bg-brand-600 hover:bg-brand-700 disabled:opacity-50 text-white text-sm rounded-md px-4 py-2">
        {busy ? "Generating…" : "Write bio"}
      </button>
      {out && (
        <div className="bg-white border border-slate-200 rounded-xl p-4 mt-4">
          <pre className="text-sm text-slate-700 whitespace-pre-wrap">{out}</pre>
          <button type="button" onClick={() => navigator.clipboard.writeText(out)} className="mt-2 text-xs text-brand-600 hover:text-brand-700">Copy</button>
        </div>
      )}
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
