import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { useAuth } from "./AuthContext";
import { analyticsApi } from "../analytics/api";
import type { Overview } from "../analytics/api";
import {
  AccessIcon, AiIcon, AnalyticsIcon, CampaignIcon, ConferenceIcon, ExhibitorIcon,
  FormIcon, PhoneIcon, SeatingIcon, SiteIcon, TaskIcon, TravelIcon, SparkleIcon
} from "../common/Icons";

export default function Dashboard() {
  const { user } = useAuth();
  const [stats, setStats] = useState<Overview | null>(null);
  useEffect(() => { analyticsApi.overview().then(setStats).catch(() => {}); }, []);

  if (!user) return null;

  const fmtMoney = (cents: number, currency: string) => {
    try { return new Intl.NumberFormat(undefined, { style: "currency", currency, maximumFractionDigits: 0 }).format(cents / 100); }
    catch { return `${currency} ${(cents / 100).toFixed(0)}`; }
  };

  const modules = [
    { to: "/sites",      label: "Sites",       desc: "Event websites & landing pages",   icon: SiteIcon,       color: "from-sky-500 to-blue-600" },
    { to: "/forms",      label: "Forms",       desc: "Registration & feedback forms",     icon: FormIcon,       color: "from-violet-500 to-purple-600" },
    { to: "/conference", label: "Conference",  desc: "Tracks, abstracts, sessions",       icon: ConferenceIcon, color: "from-indigo-500 to-blue-700" },
    { to: "/exhibitor",  label: "Exhibitor",   desc: "Booths, payments, passes",          icon: ExhibitorIcon,  color: "from-emerald-500 to-teal-600" },
    { to: "/seating",    label: "Seating",     desc: "Zones, seats, VIP profiles",        icon: SeatingIcon,    color: "from-amber-500 to-orange-600" },
    { to: "/travel",     label: "Travel",      desc: "Approvals & bookings",              icon: TravelIcon,     color: "from-cyan-500 to-sky-600" },
    { to: "/tasks",      label: "Working Bee", desc: "Field-ops task management",         icon: TaskIcon,       color: "from-lime-500 to-emerald-600" },
    { to: "/access",     label: "Access",      desc: "On-site QR scanning",               icon: AccessIcon,     color: "from-slate-500 to-slate-700" },
    { to: "/campaigns",  label: "Campaigns",   desc: "Email & SMS broadcasts",            icon: CampaignIcon,   color: "from-pink-500 to-rose-600" },
    { to: "/analytics",  label: "Analytics",   desc: "KPIs across every module",          icon: AnalyticsIcon,  color: "from-fuchsia-500 to-purple-700" },
    { to: "/ai",         label: "AI Assistant", desc: "Chat, recommendations, content",   icon: AiIcon,         color: "from-brand-600 to-indigo-700" },
    { to: "/app",        label: "Attendee app", desc: "Mobile experience preview",        icon: PhoneIcon,      color: "from-slate-700 to-slate-900" },
  ];

  return (
    <div className="max-w-7xl mx-auto px-6 py-8 space-y-8">
      {/* Hero */}
      <section className="relative overflow-hidden rounded-3xl shadow-md bg-gradient-to-br from-brand-600 via-indigo-700 to-slate-900 p-8 text-white">
        <div className="absolute -top-16 -right-16 w-72 h-72 rounded-full bg-white/10 blur-3xl" />
        <div className="absolute -bottom-20 -left-10 w-72 h-72 rounded-full bg-emerald-400/20 blur-3xl" />
        <div className="relative">
          <div className="text-xs uppercase tracking-widest text-white/70">Welcome back</div>
          <h1 className="text-3xl sm:text-4xl font-semibold mt-1">
            Hi {user.firstName ?? user.email.split("@")[0]} 👋
          </h1>
          <p className="text-white/80 mt-2 max-w-xl">
            Here's a snapshot of your event. Jump into any module below or explore the deep analytics.
          </p>
          <div className="flex flex-wrap gap-2 mt-5">
            {user.roles.map(r => (
              <span key={r} className="text-[11px] uppercase tracking-wider px-2.5 py-1 rounded-full bg-white/15 backdrop-blur border border-white/20">
                {r}
              </span>
            ))}
          </div>
        </div>
      </section>

      {/* KPIs */}
      <section>
        <div className="flex items-center justify-between mb-3">
          <h2 className="text-xs font-semibold uppercase tracking-widest text-slate-500">Live overview</h2>
          <Link to="/analytics" className="text-xs text-brand-700 hover:text-brand-800">Full analytics →</Link>
        </div>
        <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
          <Stat label="Users"             value={stats?.totalUsers ?? "—"}        sub={stats ? `${stats.totalAttendees} attendees` : undefined} accent="from-sky-500/10 to-blue-500/10" />
          <Stat label="Sessions"          value={stats?.totalSessions ?? "—"}     sub={stats ? `${stats.totalSpeakers} speakers` : undefined} accent="from-indigo-500/10 to-violet-500/10" />
          <Stat label="Booth bookings"    value={stats?.bookedBooths ?? "—"}      sub={stats ? `${stats.totalExhibitors} exhibitors` : undefined} accent="from-emerald-500/10 to-teal-500/10" />
          <Stat label="Revenue captured"  value={stats ? fmtMoney(stats.revenue.capturedCents, stats.revenue.currency) : "—"} sub={stats ? `${stats.revenue.capturedCount} payments` : undefined} accent="from-amber-500/10 to-orange-500/10" />
        </div>
      </section>

      {/* Modules */}
      <section>
        <div className="flex items-center justify-between mb-3">
          <h2 className="text-xs font-semibold uppercase tracking-widest text-slate-500">Modules</h2>
          <span className="text-xs text-slate-400 inline-flex items-center gap-1">
            <SparkleIcon width={12} height={12} /> All modules online
          </span>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
          {modules.map(m => (
            <Link key={m.to} to={m.to}
              className="group relative bg-white rounded-2xl border border-slate-200/70 p-5 hover:border-brand-500/40 hover:shadow-lg hover:-translate-y-0.5 transition overflow-hidden">
              <div className={`absolute -top-12 -right-12 w-32 h-32 rounded-full bg-gradient-to-br ${m.color} opacity-10 group-hover:opacity-20 transition`} />
              <div className={`relative w-10 h-10 rounded-xl bg-gradient-to-br ${m.color} flex items-center justify-center text-white shadow-sm`}>
                <m.icon width={20} height={20} />
              </div>
              <div className="relative mt-3">
                <div className="font-medium text-slate-800 group-hover:text-brand-700">{m.label}</div>
                <div className="text-xs text-slate-500 mt-0.5">{m.desc}</div>
              </div>
              <div className="absolute right-4 bottom-4 text-slate-300 group-hover:text-brand-600 transition">→</div>
            </Link>
          ))}
        </div>
      </section>
    </div>
  );
}

function Stat({ label, value, sub, accent }: { label: string; value: string | number; sub?: string; accent: string }) {
  return (
    <div className={`relative rounded-2xl border border-slate-200/70 bg-white p-4 overflow-hidden`}>
      <div className={`absolute inset-0 bg-gradient-to-br ${accent} opacity-60 pointer-events-none`} />
      <div className="relative">
        <div className="text-xs uppercase tracking-wide text-slate-500">{label}</div>
        <div className="text-2xl font-semibold text-slate-800 mt-1">{value}</div>
        {sub && <div className="text-xs text-slate-500 mt-0.5">{sub}</div>}
      </div>
    </div>
  );
}
