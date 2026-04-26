import { FormEvent, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { sitesApi } from "./api";
import type { Site } from "./types";
import { errorMessage } from "../common/api";

export default function SiteList() {
  const [sites, setSites] = useState<Site[]>([]);
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState<string | null>(null);
  const [creating, setCreating] = useState(false);
  const [name, setName] = useState("");
  const [slug, setSlug] = useState("");

  async function load() {
    setLoading(true);
    try {
      setSites(await sitesApi.list());
    } catch (e) {
      setErr(errorMessage(e));
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { load(); }, []);

  async function onCreate(e: FormEvent) {
    e.preventDefault();
    setErr(null);
    try {
      await sitesApi.create({ name, slug });
      setName(""); setSlug(""); setCreating(false);
      await load();
    } catch (e) {
      setErr(errorMessage(e));
    }
  }

  return (
    <div className="max-w-5xl mx-auto px-6 py-8">
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-semibold text-slate-800">Event sites</h1>
        <button
          onClick={() => setCreating(!creating)}
          className="bg-brand-600 hover:bg-brand-700 text-white text-sm font-medium px-4 py-2 rounded-md"
        >
          {creating ? "Cancel" : "+ New site"}
        </button>
      </div>

      {creating && (
        <form onSubmit={onCreate} className="bg-white border border-slate-200 rounded-lg p-4 mb-6 grid grid-cols-1 md:grid-cols-3 gap-3">
          <input
            placeholder="Name (e.g. TechConf 2026)"
            value={name} onChange={e => setName(e.target.value)} required
            className="rounded-md border border-slate-300 px-3 py-2 col-span-1"
          />
          <input
            placeholder="slug (e.g. techconf-2026)"
            value={slug} onChange={e => setSlug(e.target.value)} required pattern="^[a-z0-9](?:[a-z0-9-]*[a-z0-9])?$"
            className="rounded-md border border-slate-300 px-3 py-2 col-span-1"
          />
          <button className="bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-4 py-2">Create</button>
        </form>
      )}

      {err && <div className="mb-4 rounded-md bg-red-50 border border-red-200 px-3 py-2 text-sm text-red-700">{err}</div>}
      {loading ? <div className="text-slate-500">Loading…</div> : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {sites.length === 0 && (
            <div className="text-slate-500 col-span-full">No sites yet — create one to get started.</div>
          )}
          {sites.map(s => (
            <Link to={`/sites/${s.id}`} key={s.id}
              className="block bg-white rounded-xl border border-slate-200 p-5 hover:border-brand-500 transition shadow-sm">
              <div className="flex items-start justify-between gap-2 mb-2">
                <h3 className="font-semibold text-slate-800">{s.name}</h3>
                <StatusBadge status={s.status} />
              </div>
              <p className="text-xs text-slate-500 mb-3">/{s.slug}</p>
              {s.description && <p className="text-sm text-slate-600 line-clamp-2">{s.description}</p>}
            </Link>
          ))}
        </div>
      )}
    </div>
  );
}

function StatusBadge({ status }: { status: string }) {
  const map: Record<string, string> = {
    PUBLISHED: "bg-emerald-50 text-emerald-700 border-emerald-200",
    DRAFT:     "bg-slate-50 text-slate-600 border-slate-200",
    ARCHIVED:  "bg-amber-50 text-amber-700 border-amber-200",
  };
  return (
    <span className={`text-xs font-medium px-2 py-0.5 rounded-full border ${map[status] ?? map.DRAFT}`}>
      {status}
    </span>
  );
}
