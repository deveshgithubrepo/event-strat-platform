import { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import { publicSitesApi } from "../sites/api";
import type { PublicSection, PublicSite } from "../sites/types";
import { errorMessage } from "../common/api";

export default function PublicSitePage() {
  const { slug } = useParams<{ slug: string }>();
  const [site, setSite] = useState<PublicSite | null>(null);
  const [err, setErr] = useState<string | null>(null);

  useEffect(() => {
    if (!slug) return;
    publicSitesApi.get(slug).then(setSite).catch(e => setErr(errorMessage(e)));
  }, [slug]);

  if (err) return <div className="max-w-xl mx-auto p-6 text-red-600">{err}</div>;
  if (!site) return <div className="p-6 text-slate-500">Loading…</div>;

  const home = site.pages.find(p => p.home) ?? site.pages[0];
  const primary = site.primaryColor ?? "#2563eb";
  const secondary = site.secondaryColor ?? "#1e293b";

  return (
    <div style={{ "--primary": primary, "--secondary": secondary } as React.CSSProperties}>
      <header className="border-b border-slate-200 bg-white sticky top-0 z-10">
        <div className="max-w-5xl mx-auto px-6 py-4 flex items-center justify-between">
          <div className="flex items-center gap-3">
            {site.logoUrl && <img src={site.logoUrl} alt="" className="h-8" />}
            <div className="text-lg font-semibold text-slate-800">{site.name}</div>
          </div>
          <nav className="text-sm text-slate-600 flex gap-4">
            {site.pages.map(p => <a key={p.slug} href={`#${p.slug}`} className="hover:text-slate-900">{p.title}</a>)}
          </nav>
        </div>
      </header>

      <main>
        {home?.sections.map((s, i) => <SectionRenderer key={i} section={s} primary={primary} secondary={secondary} />)}
      </main>

      <footer className="border-t border-slate-200 bg-white mt-12">
        <div className="max-w-5xl mx-auto px-6 py-6 text-sm text-slate-500">
          © {new Date().getFullYear()} {site.name}
        </div>
      </footer>
    </div>
  );
}

function SectionRenderer({ section, primary }: { section: PublicSection; primary: string; secondary: string }) {
  const p = section.props as Record<string, unknown>;
  switch (section.type) {
    case "HERO":
      return (
        <section className="py-20 px-6 text-white" style={{ background: `linear-gradient(135deg, ${primary}, #0f172a)` }}>
          <div className="max-w-5xl mx-auto text-center">
            <h1 className="text-5xl font-bold">{(p.title as string) ?? ""}</h1>
            {p.subtitle && <p className="mt-4 text-lg text-white/80">{p.subtitle as string}</p>}
            {p.ctaLabel && (
              <a href={(p.ctaUrl as string) ?? "#"} className="inline-block mt-6 bg-white text-slate-900 font-medium px-6 py-3 rounded-md hover:bg-slate-100">
                {p.ctaLabel as string}
              </a>
            )}
          </div>
        </section>
      );
    case "AGENDA":
      return (
        <section className="py-16 px-6 bg-white">
          <div className="max-w-3xl mx-auto">
            <h2 className="text-3xl font-semibold text-slate-800 mb-8">{(p.title as string) ?? "Agenda"}</h2>
            <div className="divide-y divide-slate-200">
              {((p.items as Array<Record<string, string>>) ?? []).map((it, i) => (
                <div key={i} className="py-4 flex gap-4">
                  <div className="font-mono text-slate-500 w-20 flex-shrink-0">{it.time}</div>
                  <div>
                    <div className="font-medium text-slate-800">{it.title}</div>
                    {it.speaker && <div className="text-sm text-slate-500">{it.speaker}</div>}
                  </div>
                </div>
              ))}
            </div>
          </div>
        </section>
      );
    case "SPEAKERS":
      return (
        <section className="py-16 px-6 bg-slate-50">
          <div className="max-w-5xl mx-auto">
            <h2 className="text-3xl font-semibold text-slate-800 mb-8">{(p.title as string) ?? "Speakers"}</h2>
            <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-6">
              {((p.items as Array<Record<string, string>>) ?? []).map((it, i) => (
                <div key={i} className="text-center">
                  {it.photo && <img src={it.photo} alt={it.name} className="w-24 h-24 rounded-full object-cover mx-auto mb-3" />}
                  {!it.photo && <div className="w-24 h-24 rounded-full bg-slate-200 mx-auto mb-3" />}
                  <div className="font-medium text-slate-800">{it.name}</div>
                  <div className="text-sm text-slate-500">{it.role}</div>
                </div>
              ))}
            </div>
          </div>
        </section>
      );
    case "RICH_TEXT":
      return (
        <section className="py-16 px-6 bg-white">
          <div className="max-w-3xl mx-auto prose prose-slate">
            {p.title && <h2 className="text-3xl font-semibold text-slate-800 mb-4">{p.title as string}</h2>}
            <p className="text-slate-700 whitespace-pre-line">{(p.body as string) ?? ""}</p>
          </div>
        </section>
      );
    case "CTA":
      return (
        <section className="py-16 px-6" style={{ background: primary }}>
          <div className="max-w-3xl mx-auto text-center text-white">
            <h2 className="text-3xl font-semibold">{(p.title as string) ?? ""}</h2>
            {p.subtitle && <p className="mt-2 text-white/80">{p.subtitle as string}</p>}
            {p.ctaLabel && (
              <a href={(p.ctaUrl as string) ?? "#"} className="inline-block mt-6 bg-white text-slate-900 font-medium px-6 py-3 rounded-md hover:bg-slate-100">
                {p.ctaLabel as string}
              </a>
            )}
          </div>
        </section>
      );
    case "GALLERY":
      return (
        <section className="py-16 px-6 bg-white">
          <div className="max-w-5xl mx-auto">
            <h2 className="text-3xl font-semibold text-slate-800 mb-8">{(p.title as string) ?? "Gallery"}</h2>
            <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-3">
              {((p.images as string[]) ?? []).map((src, i) => (
                <img key={i} src={src} alt="" className="aspect-square w-full object-cover rounded-md" />
              ))}
            </div>
          </div>
        </section>
      );
    case "FORM_EMBED":
      return (
        <section className="py-16 px-6 bg-white">
          <div className="max-w-xl mx-auto">
            {p.formSlug ? (
              <a href={`/forms/${p.formSlug as string}`} className="inline-block bg-brand-600 hover:bg-brand-700 text-white font-medium px-6 py-3 rounded-md">
                Open form ↗
              </a>
            ) : <p className="text-slate-500">Set <code>formSlug</code> in this section's props.</p>}
          </div>
        </section>
      );
    case "SPONSORS":
      return (
        <section className="py-16 px-6 bg-slate-50">
          <div className="max-w-5xl mx-auto">
            <h2 className="text-3xl font-semibold text-slate-800 mb-8">{(p.title as string) ?? "Sponsors"}</h2>
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-6 items-center">
              {((p.items as Array<{ name: string; logo?: string }>) ?? []).map((it, i) => (
                <div key={i} className="text-center">
                  {it.logo ? <img src={it.logo} alt={it.name} className="h-12 mx-auto" /> : <div className="text-slate-700 font-medium">{it.name}</div>}
                </div>
              ))}
            </div>
          </div>
        </section>
      );
    case "FAQ":
      return (
        <section className="py-16 px-6 bg-white">
          <div className="max-w-3xl mx-auto">
            <h2 className="text-3xl font-semibold text-slate-800 mb-6">{(p.title as string) ?? "FAQ"}</h2>
            <div className="space-y-3">
              {((p.items as Array<{ q: string; a: string }>) ?? []).map((it, i) => (
                <details key={i} className="border border-slate-200 rounded-md p-3">
                  <summary className="font-medium text-slate-800 cursor-pointer">{it.q}</summary>
                  <p className="mt-2 text-sm text-slate-600">{it.a}</p>
                </details>
              ))}
            </div>
          </div>
        </section>
      );
    default:
      return null;
  }
}
