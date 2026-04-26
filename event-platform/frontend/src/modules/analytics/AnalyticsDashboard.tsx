import { useEffect, useState } from "react";
import { analyticsApi } from "./api";
import type {
  EngagementSummary, FunnelStep, Overview, TimeSeries, TopItem,
} from "./api";
import { BarChart, Funnel, HBarList, KpiCard, LineChart } from "./charts";
import { errorMessage } from "../common/api";

export default function AnalyticsDashboard() {
  const [overview, setOverview] = useState<Overview | null>(null);
  const [registrations, setRegistrations] = useState<TimeSeries | null>(null);
  const [revenue, setRevenue] = useState<TimeSeries | null>(null);
  const [topSessions, setTopSessions] = useState<TopItem[]>([]);
  const [byTrack, setByTrack] = useState<TopItem[]>([]);
  const [engagement, setEngagement] = useState<EngagementSummary | null>(null);
  const [funnel, setFunnel] = useState<FunnelStep[]>([]);
  const [days, setDays] = useState(30);
  const [err, setErr] = useState<string | null>(null);

  async function load() {
    try {
      const [o, r, rev, top, t, eng, f] = await Promise.all([
        analyticsApi.overview(),
        analyticsApi.registrations(days),
        analyticsApi.revenue(days),
        analyticsApi.topSessions(8),
        analyticsApi.sessionsByTrack(),
        analyticsApi.engagement(),
        analyticsApi.funnel(),
      ]);
      setOverview(o); setRegistrations(r); setRevenue(rev);
      setTopSessions(top); setByTrack(t); setEngagement(eng); setFunnel(f);
    } catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { load(); }, [days]);

  if (err) return <div className="p-6 text-red-600">{err}</div>;
  if (!overview) return <div className="p-6 text-slate-500">Loading…</div>;

  const fmtMoney = (cents: number) => {
    const value = cents / 100;
    try {
      return new Intl.NumberFormat(undefined, {
        style: "currency", currency: overview.revenue.currency, maximumFractionDigits: 0
      }).format(value);
    } catch { return `${overview.revenue.currency} ${value.toFixed(0)}`; }
  };

  const regPoints = registrations?.points.map(p => ({
    label: shortDate(p.date), value: p.count,
  })) ?? [];
  const revPoints = revenue?.points.map(p => ({
    label: shortDate(p.date), value: p.count,
  })) ?? [];

  return (
    <div className="max-w-6xl mx-auto px-6 py-8 space-y-6">
      <div className="flex justify-between items-center">
        <div>
          <h1 className="text-2xl font-semibold text-slate-800">Analytics</h1>
          <p className="text-sm text-slate-500">Live aggregations across every module.</p>
        </div>
        <select value={days} onChange={e => setDays(Number(e.target.value))} className="border border-slate-300 rounded-md text-sm px-2 py-1 bg-white">
          <option value={7}>Last 7 days</option>
          <option value={30}>Last 30 days</option>
          <option value={90}>Last 90 days</option>
        </select>
      </div>

      <section>
        <h2 className="text-xs uppercase tracking-wide text-slate-500 mb-2">KPIs</h2>
        <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-6 gap-3">
          <KpiCard label="Total users" value={overview.totalUsers} sub={`${overview.totalAttendees} attendees`} />
          <KpiCard label="Speakers" value={overview.totalSpeakers} />
          <KpiCard label="Exhibitors" value={overview.totalExhibitors} />
          <KpiCard label="Sessions" value={overview.totalSessions} />
          <KpiCard label="Booth bookings" value={overview.bookedBooths} />
          <KpiCard label="Form submissions" value={overview.submissions} />
          <KpiCard label="Revenue captured" value={fmtMoney(overview.revenue.capturedCents)}
            sub={`${overview.revenue.capturedCount} payments`} color="bg-emerald-50" />
          <KpiCard label="Revenue pending" value={fmtMoney(overview.revenue.pendingCents)}
            sub={`${overview.revenue.pendingCount} pending`} color="bg-amber-50" />
          <KpiCard label="Open tasks" value={overview.openTasks} />
          <KpiCard label="Unread messages" value={overview.unreadMessages} />
        </div>
      </section>

      <section className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <Panel title={`Registrations · last ${days} days`}>
          {regPoints.length > 0 && <LineChart data={regPoints} />}
        </Panel>
        <Panel title={`Revenue captured (per day, ${overview.revenue.currency})`}>
          {revPoints.length > 0 && <LineChart data={revPoints} format={(n) => fmtMoney(n)} color="#10b981" />}
        </Panel>
      </section>

      <section className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <Panel title="Top sessions by bookmarks">
          <HBarList items={topSessions.map(t => ({ label: t.label, value: t.value, secondary: t.secondary }))} />
        </Panel>
        <Panel title="Sessions by track">
          <BarChart data={byTrack.map(t => ({ label: t.label, value: t.value }))} color="#8b5cf6" />
        </Panel>
      </section>

      <section className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <Panel title="Registration funnel">
          <Funnel steps={funnel} />
        </Panel>
        <Panel title="Engagement">
          {engagement && <div className="grid grid-cols-2 gap-3">
            <KpiCard label="Messages sent" value={engagement.messagesSent} />
            <KpiCard label="Connection requests" value={engagement.meetingRequests} sub={`${engagement.acceptedConnections} accepted`} />
            <KpiCard label="Agenda bookmarks" value={engagement.agendaBookmarks} />
            <KpiCard label="Form submissions" value={engagement.formSubmissions} />
            <KpiCard label="Access scans" value={engagement.accessScans} />
          </div>}
        </Panel>
      </section>
    </div>
  );
}

function Panel({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <section>
      <h2 className="text-xs uppercase tracking-wide text-slate-500 mb-2">{title}</h2>
      {children}
    </section>
  );
}

function shortDate(iso: string): string {
  const d = new Date(iso);
  return `${d.getMonth() + 1}/${d.getDate()}`;
}
