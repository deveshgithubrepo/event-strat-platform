import { FormEvent, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { formsApi } from "./api";
import type { FormDef } from "./types";
import { errorMessage } from "../common/api";

export default function FormList() {
  const [forms, setForms] = useState<FormDef[]>([]);
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState<string | null>(null);
  const [creating, setCreating] = useState(false);
  const [name, setName] = useState("");
  const [slug, setSlug] = useState("");

  async function load() {
    setLoading(true);
    try { setForms(await formsApi.list()); }
    catch (e) { setErr(errorMessage(e)); }
    finally { setLoading(false); }
  }
  useEffect(() => { load(); }, []);

  async function onCreate(e: FormEvent) {
    e.preventDefault();
    try {
      await formsApi.create({ name, slug });
      setName(""); setSlug(""); setCreating(false);
      load();
    } catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <div className="max-w-5xl mx-auto px-6 py-8">
      <div className="flex justify-between items-center mb-6">
        <h1 className="text-2xl font-semibold text-slate-800">Forms</h1>
        <button onClick={() => setCreating(!creating)} className="bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-4 py-2">
          {creating ? "Cancel" : "+ New form"}
        </button>
      </div>

      {creating && (
        <form onSubmit={onCreate} className="bg-white border border-slate-200 rounded-lg p-4 mb-6 grid grid-cols-1 md:grid-cols-3 gap-3">
          <input value={name} onChange={e => setName(e.target.value)} placeholder="Form name" required className="rounded-md border border-slate-300 px-3 py-2" />
          <input value={slug} onChange={e => setSlug(e.target.value)} placeholder="slug" pattern="^[a-z0-9](?:[a-z0-9-]*[a-z0-9])?$" required className="rounded-md border border-slate-300 px-3 py-2" />
          <button className="bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-2">Create</button>
        </form>
      )}

      {err && <div className="mb-4 rounded-md bg-red-50 border border-red-200 px-3 py-2 text-sm text-red-700">{err}</div>}
      {loading ? <div className="text-slate-500">Loading…</div> : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {forms.length === 0 && <div className="text-slate-500 col-span-full">No forms yet.</div>}
          {forms.map(f => (
            <Link to={`/forms/${f.id}`} key={f.id} className="block bg-white rounded-xl border border-slate-200 p-5 hover:border-brand-500 transition shadow-sm">
              <div className="flex items-start justify-between mb-1">
                <h3 className="font-semibold text-slate-800">{f.name}</h3>
                <span className={`text-xs px-2 py-0.5 rounded-full border ${f.status === "PUBLISHED" ? "bg-emerald-50 text-emerald-700 border-emerald-200" : "bg-slate-50 text-slate-600 border-slate-200"}`}>{f.status}</span>
              </div>
              <p className="text-xs text-slate-500 mb-2">/{f.slug}</p>
              {f.description && <p className="text-sm text-slate-600 line-clamp-2">{f.description}</p>}
            </Link>
          ))}
        </div>
      )}
    </div>
  );
}
