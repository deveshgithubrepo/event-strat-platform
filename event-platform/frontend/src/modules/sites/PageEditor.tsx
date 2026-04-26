import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { pagesApi, sectionsApi, sitesApi } from "./api";
import { SECTION_DEFAULTS, SECTION_TYPES } from "./types";
import type { Page, Section, SectionType, Site } from "./types";
import { errorMessage } from "../common/api";

export default function PageEditor() {
  const { siteId, pageId } = useParams<{ siteId: string; pageId: string }>();
  const sId = Number(siteId), pId = Number(pageId);

  const [site, setSite] = useState<Site | null>(null);
  const [page, setPage] = useState<Page | null>(null);
  const [sections, setSections] = useState<Section[]>([]);
  const [err, setErr] = useState<string | null>(null);
  const [activeId, setActiveId] = useState<number | null>(null);

  async function refresh() {
    try {
      const [s, p, secs] = await Promise.all([
        sitesApi.get(sId), pagesApi.get(pId), sectionsApi.list(pId),
      ]);
      setSite(s); setPage(p); setSections(secs);
    } catch (e) { setErr(errorMessage(e)); }
  }

  useEffect(() => { refresh(); }, [pId]);

  async function addSection(type: SectionType) {
    try {
      await sectionsApi.create(pId, { type, props: SECTION_DEFAULTS[type] });
      refresh();
    } catch (e) { setErr(errorMessage(e)); }
  }

  async function moveSection(id: number, dir: -1 | 1) {
    const idx = sections.findIndex(s => s.id === id);
    const target = idx + dir;
    if (target < 0 || target >= sections.length) return;
    const next = [...sections];
    [next[idx], next[target]] = [next[target], next[idx]];
    setSections(next);
    try { await sectionsApi.reorder(pId, next.map(s => s.id)); }
    catch (e) { setErr(errorMessage(e)); refresh(); }
  }

  async function removeSection(id: number) {
    if (!confirm("Delete this section?")) return;
    try { await sectionsApi.remove(id); refresh(); }
    catch (e) { setErr(errorMessage(e)); }
  }

  async function updateSection(id: number, props: Record<string, unknown>) {
    try {
      await sectionsApi.update(id, { props } as Partial<Section>);
      setSections(prev => prev.map(s => s.id === id ? { ...s, props } : s));
    } catch (e) { setErr(errorMessage(e)); }
  }

  if (!site || !page) return <div className="p-6 text-slate-500">Loading…</div>;

  const active = sections.find(s => s.id === activeId);

  return (
    <div className="max-w-6xl mx-auto px-6 py-8">
      <Link to={`/sites/${sId}`} className="text-sm text-brand-600 hover:underline">← {site.name}</Link>
      <h1 className="text-2xl font-semibold text-slate-800 mt-2">{page.title}</h1>
      <p className="text-sm text-slate-500 mb-6">/{site.slug}/{page.slug}</p>

      {err && <div className="mb-4 rounded-md bg-red-50 border border-red-200 px-3 py-2 text-sm text-red-700">{err}</div>}

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-medium text-slate-600 uppercase tracking-wide">Sections</h2>
            <select onChange={e => { if (e.target.value) { addSection(e.target.value as SectionType); e.target.value = ""; } }} className="border border-slate-300 rounded-md text-sm px-2 py-1 bg-white">
              <option value="">+ Add section…</option>
              {SECTION_TYPES.map(t => <option key={t} value={t}>{t}</option>)}
            </select>
          </div>

          {sections.length === 0 && (
            <div className="bg-white border border-dashed border-slate-300 rounded-lg p-6 text-center text-slate-500 text-sm">
              No sections yet. Add one to start building this page.
            </div>
          )}

          {sections.map((s, i) => (
            <div key={s.id} onClick={() => setActiveId(s.id)}
              className={`bg-white border rounded-lg p-4 cursor-pointer transition ${activeId === s.id ? "border-brand-500 ring-1 ring-brand-500" : "border-slate-200 hover:border-slate-300"}`}>
              <div className="flex items-center justify-between">
                <div>
                  <div className="text-xs font-mono uppercase text-slate-500">{s.type}</div>
                  <div className="text-sm font-medium text-slate-800 mt-0.5">{(s.props as { title?: string }).title || "(no title)"}</div>
                </div>
                <div className="flex items-center gap-1">
                  <button onClick={e => { e.stopPropagation(); moveSection(s.id, -1); }} disabled={i === 0} className="text-slate-400 hover:text-slate-600 disabled:opacity-30 px-2">▲</button>
                  <button onClick={e => { e.stopPropagation(); moveSection(s.id, 1); }} disabled={i === sections.length - 1} className="text-slate-400 hover:text-slate-600 disabled:opacity-30 px-2">▼</button>
                  <button onClick={e => { e.stopPropagation(); removeSection(s.id); }} className="text-xs text-red-600 hover:text-red-700 ml-2">✕</button>
                </div>
              </div>
            </div>
          ))}
        </div>

        <aside className="lg:col-span-1">
          <div className="bg-white border border-slate-200 rounded-lg p-4 sticky top-6">
            <h3 className="text-sm font-medium text-slate-600 uppercase tracking-wide mb-3">Properties</h3>
            {!active && <div className="text-sm text-slate-500">Select a section to edit its properties.</div>}
            {active && <PropsEditor key={active.id} props={active.props} onSave={p => updateSection(active.id, p)} />}
          </div>
        </aside>
      </div>
    </div>
  );
}

function PropsEditor({ props, onSave }: { props: Record<string, unknown>; onSave: (p: Record<string, unknown>) => void }) {
  const [text, setText] = useState(JSON.stringify(props, null, 2));
  const [err, setErr] = useState<string | null>(null);

  function save() {
    try {
      const parsed = JSON.parse(text);
      setErr(null);
      onSave(parsed);
    } catch (e) {
      setErr("Invalid JSON: " + (e as Error).message);
    }
  }

  return (
    <div>
      <textarea value={text} onChange={e => setText(e.target.value)} rows={14}
        className="w-full font-mono text-xs border border-slate-300 rounded-md p-2 focus:outline-none focus:ring-2 focus:ring-brand-500" />
      {err && <div className="text-xs text-red-600 mt-1">{err}</div>}
      <button onClick={save} className="mt-2 w-full bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-2">
        Save section
      </button>
      <p className="text-xs text-slate-500 mt-2">Edit the section's props as JSON. Each section type has its own schema (title, items, ctaUrl, etc.).</p>
    </div>
  );
}
