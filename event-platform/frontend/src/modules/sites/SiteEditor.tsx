import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { pagesApi, sitesApi } from "./api";
import type { Page, Site } from "./types";
import { errorMessage } from "../common/api";

export default function SiteEditor() {
  const { id } = useParams<{ id: string }>();
  const siteId = Number(id);

  const [site, setSite] = useState<Site | null>(null);
  const [pages, setPages] = useState<Page[]>([]);
  const [err, setErr] = useState<string | null>(null);
  const [tab, setTab] = useState<"pages" | "branding">("pages");

  async function refresh() {
    try {
      const [s, p] = await Promise.all([sitesApi.get(siteId), pagesApi.list(siteId)]);
      setSite(s); setPages(p);
    } catch (e) { setErr(errorMessage(e)); }
  }

  useEffect(() => { refresh(); }, [siteId]);

  async function onPublishToggle() {
    if (!site) return;
    try {
      const next = site.status === "PUBLISHED" ? await sitesApi.unpublish(siteId) : await sitesApi.publish(siteId);
      setSite(next);
    } catch (e) { setErr(errorMessage(e)); }
  }

  async function onCreatePage() {
    const title = prompt("Page title");
    if (!title) return;
    const slug = prompt("Page slug (lowercase, hyphenated)", title.toLowerCase().replace(/\s+/g, "-"));
    if (!slug) return;
    try {
      await pagesApi.create(siteId, { title, slug });
      refresh();
    } catch (e) { setErr(errorMessage(e)); }
  }

  async function movePage(pageId: number, dir: -1 | 1) {
    const idx = pages.findIndex(p => p.id === pageId);
    const target = idx + dir;
    if (target < 0 || target >= pages.length) return;
    const next = [...pages];
    [next[idx], next[target]] = [next[target], next[idx]];
    setPages(next);
    try {
      await pagesApi.reorder(siteId, next.map(p => p.id));
    } catch (e) { setErr(errorMessage(e)); refresh(); }
  }

  async function deletePage(pageId: number) {
    if (!confirm("Delete this page?")) return;
    try {
      await pagesApi.remove(pageId);
      refresh();
    } catch (e) { setErr(errorMessage(e)); }
  }

  if (!site) return <div className="p-6 text-slate-500">Loading…</div>;

  return (
    <div className="max-w-5xl mx-auto px-6 py-8">
      <Link to="/sites" className="text-sm text-brand-600 hover:underline">← All sites</Link>

      <div className="flex items-center justify-between mt-2 mb-6 gap-4">
        <div>
          <h1 className="text-2xl font-semibold text-slate-800">{site.name}</h1>
          <p className="text-sm text-slate-500">/{site.slug}{site.subdomain && <span> · subdomain: {site.subdomain}</span>}</p>
        </div>
        <div className="flex items-center gap-2">
          <a href={`/preview/${site.slug}`} target="_blank" rel="noreferrer"
            className="text-sm border border-slate-300 hover:border-slate-400 px-3 py-1.5 rounded-md">
            Preview
          </a>
          <button onClick={onPublishToggle}
            className={`text-sm font-medium px-3 py-1.5 rounded-md text-white ${
              site.status === "PUBLISHED" ? "bg-amber-600 hover:bg-amber-700" : "bg-emerald-600 hover:bg-emerald-700"}`}>
            {site.status === "PUBLISHED" ? "Unpublish" : "Publish"}
          </button>
        </div>
      </div>

      {err && <div className="mb-4 rounded-md bg-red-50 border border-red-200 px-3 py-2 text-sm text-red-700">{err}</div>}

      <div className="border-b border-slate-200 mb-6 flex gap-6">
        {(["pages", "branding"] as const).map(t => (
          <button key={t} onClick={() => setTab(t)}
            className={`pb-3 text-sm font-medium ${tab === t ? "text-brand-700 border-b-2 border-brand-600" : "text-slate-500"}`}>
            {t === "pages" ? "Pages" : "Branding"}
          </button>
        ))}
      </div>

      {tab === "pages" && (
        <div>
          <div className="flex justify-end mb-3">
            <button onClick={onCreatePage}
              className="bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-1.5">+ New page</button>
          </div>
          <div className="bg-white rounded-lg border border-slate-200 divide-y divide-slate-100">
            {pages.length === 0 && (
              <div className="p-4 text-sm text-slate-500">No pages yet.</div>
            )}
            {pages.map((p, i) => (
              <div key={p.id} className="p-4 flex items-center gap-3">
                <div className="flex flex-col">
                  <button disabled={i === 0} onClick={() => movePage(p.id, -1)} className="text-slate-400 hover:text-slate-600 disabled:opacity-30">▲</button>
                  <button disabled={i === pages.length - 1} onClick={() => movePage(p.id, 1)} className="text-slate-400 hover:text-slate-600 disabled:opacity-30">▼</button>
                </div>
                <Link to={`/sites/${siteId}/pages/${p.id}`} className="flex-1">
                  <div className="text-sm font-medium text-slate-800">{p.title}</div>
                  <div className="text-xs text-slate-500">/{p.slug} {p.home && <span className="ml-2 inline-block px-1.5 py-0.5 text-[10px] bg-brand-50 text-brand-700 rounded">HOME</span>}</div>
                </Link>
                <button onClick={() => deletePage(p.id)} className="text-xs text-red-600 hover:text-red-700">Delete</button>
              </div>
            ))}
          </div>
        </div>
      )}

      {tab === "branding" && <BrandingEditor site={site} onChange={s => setSite(s)} />}
    </div>
  );
}

function BrandingEditor({ site, onChange }: { site: Site; onChange: (s: Site) => void }) {
  const [draft, setDraft] = useState({
    primaryColor: site.primaryColor ?? "#2563eb",
    secondaryColor: site.secondaryColor ?? "#1e293b",
    logoUrl: site.logoUrl ?? "",
    faviconUrl: site.faviconUrl ?? "",
    theme: site.theme ?? "default",
  });
  const [err, setErr] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  async function save() {
    setErr(null);
    setSaving(true);
    try {
      const next = await sitesApi.update(site.id, draft as Partial<Site>);
      onChange(next);
    } catch (e) {
      setErr(errorMessage(e));
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="bg-white rounded-lg border border-slate-200 p-5 max-w-xl space-y-4">
      <Field label="Primary color">
        <input type="color" value={draft.primaryColor} onChange={e => setDraft({ ...draft, primaryColor: e.target.value })} />
        <input type="text" value={draft.primaryColor} onChange={e => setDraft({ ...draft, primaryColor: e.target.value })} className="ml-3 border border-slate-300 rounded-md px-2 py-1 text-sm w-32" />
      </Field>
      <Field label="Secondary color">
        <input type="color" value={draft.secondaryColor} onChange={e => setDraft({ ...draft, secondaryColor: e.target.value })} />
        <input type="text" value={draft.secondaryColor} onChange={e => setDraft({ ...draft, secondaryColor: e.target.value })} className="ml-3 border border-slate-300 rounded-md px-2 py-1 text-sm w-32" />
      </Field>
      <Field label="Logo URL"><input className="w-full border border-slate-300 rounded-md px-2 py-1 text-sm" value={draft.logoUrl} onChange={e => setDraft({ ...draft, logoUrl: e.target.value })} /></Field>
      <Field label="Favicon URL"><input className="w-full border border-slate-300 rounded-md px-2 py-1 text-sm" value={draft.faviconUrl} onChange={e => setDraft({ ...draft, faviconUrl: e.target.value })} /></Field>
      <Field label="Theme">
        <select value={draft.theme} onChange={e => setDraft({ ...draft, theme: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1 text-sm bg-white">
          <option value="default">Default</option>
          <option value="dark">Dark</option>
          <option value="minimal">Minimal</option>
        </select>
      </Field>
      {err && <div className="text-sm text-red-600">{err}</div>}
      <button onClick={save} disabled={saving} className="bg-brand-600 hover:bg-brand-700 disabled:opacity-50 text-white text-sm rounded-md px-4 py-2">
        {saving ? "Saving…" : "Save branding"}
      </button>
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
