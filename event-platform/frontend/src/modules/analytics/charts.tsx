import { useMemo } from "react";

export function KpiCard({ label, value, sub, color = "bg-white" }: {
  label: string; value: string | number; sub?: string; color?: string;
}) {
  return (
    <div className={`rounded-xl border border-slate-200 ${color} p-4`}>
      <div className="text-xs uppercase tracking-wide text-slate-500">{label}</div>
      <div className="text-2xl font-semibold text-slate-800 mt-1">{value}</div>
      {sub && <div className="text-xs text-slate-500 mt-0.5">{sub}</div>}
    </div>
  );
}

interface LinePoint { label: string; value: number; }

export function BarChart({ data, height = 160, color = "#2563eb", format }: {
  data: LinePoint[]; height?: number; color?: string;
  format?: (n: number) => string;
}) {
  const max = useMemo(() => Math.max(1, ...data.map(d => d.value)), [data]);
  const fmt = format ?? ((n: number) => String(n));
  if (data.length === 0) return <Empty />;

  return (
    <div className="bg-white rounded-xl border border-slate-200 p-4">
      <div className="flex items-end gap-1" style={{ height }}>
        {data.map((d, i) => {
          const h = (d.value / max) * (height - 30);
          return (
            <div key={i} className="flex-1 min-w-0 flex flex-col items-center justify-end gap-1" title={`${d.label}: ${fmt(d.value)}`}>
              <div className="text-[10px] text-slate-500 truncate">{d.value > 0 ? fmt(d.value) : ""}</div>
              <div className="w-full rounded-t transition-all" style={{ background: color, height: Math.max(2, h) }} />
            </div>
          );
        })}
      </div>
      <div className="flex gap-1 mt-2 text-[10px] text-slate-400">
        {data.map((d, i) => (
          <div key={i} className="flex-1 min-w-0 truncate text-center">{d.label}</div>
        ))}
      </div>
    </div>
  );
}

export function LineChart({ data, height = 160, color = "#2563eb", format }: {
  data: LinePoint[]; height?: number; color?: string;
  format?: (n: number) => string;
}) {
  if (data.length === 0) return <Empty />;
  const max = Math.max(1, ...data.map(d => d.value));
  const w = 600;
  const padX = 20, padY = 16;
  const stepX = (w - padX * 2) / Math.max(1, data.length - 1);
  const points = data.map((d, i) => {
    const x = padX + i * stepX;
    const y = height - padY - (d.value / max) * (height - padY * 2);
    return `${x},${y}`;
  }).join(" ");
  const areaPath = `M ${padX},${height - padY} L ${points.split(" ").join(" L ")} L ${w - padX},${height - padY} Z`;
  const fmt = format ?? ((n: number) => String(n));

  return (
    <div className="bg-white rounded-xl border border-slate-200 p-4">
      <svg viewBox={`0 0 ${w} ${height}`} preserveAspectRatio="none" className="w-full" style={{ height }}>
        <defs>
          <linearGradient id="grad" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor={color} stopOpacity="0.25" />
            <stop offset="100%" stopColor={color} stopOpacity="0" />
          </linearGradient>
        </defs>
        <path d={areaPath} fill="url(#grad)" />
        <polyline fill="none" stroke={color} strokeWidth="2" points={points} />
        {data.map((d, i) => {
          const [x, y] = (points.split(" ")[i] || "0,0").split(",").map(Number);
          return <circle key={i} cx={x} cy={y} r="2.5" fill={color} />;
        })}
      </svg>
      <div className="flex justify-between text-[10px] text-slate-400 mt-1">
        <span>{data[0].label}</span>
        <span>{data[data.length - 1].label}</span>
      </div>
      <div className="text-xs text-slate-500 mt-1">
        Max: <span className="font-medium text-slate-700">{fmt(max)}</span> ·
        Total: <span className="font-medium text-slate-700">{fmt(data.reduce((s, d) => s + d.value, 0))}</span>
      </div>
    </div>
  );
}

export function HBarList({ items, color = "#2563eb", format }: {
  items: { label: string; value: number; secondary?: string }[];
  color?: string;
  format?: (n: number) => string;
}) {
  if (items.length === 0) return <Empty />;
  const max = Math.max(1, ...items.map(i => i.value));
  const fmt = format ?? ((n: number) => String(n));
  return (
    <div className="bg-white rounded-xl border border-slate-200 p-4 space-y-2">
      {items.map((it, i) => (
        <div key={i}>
          <div className="flex justify-between items-baseline text-xs">
            <span className="text-slate-700 truncate">{it.label}</span>
            <span className="text-slate-500 font-mono">{fmt(it.value)}</span>
          </div>
          <div className="h-2 bg-slate-100 rounded-full overflow-hidden mt-1">
            <div className="h-full rounded-full" style={{ width: `${(it.value / max) * 100}%`, background: color }} />
          </div>
          {it.secondary && <div className="text-[10px] text-slate-400 mt-0.5">{it.secondary}</div>}
        </div>
      ))}
    </div>
  );
}

export function Funnel({ steps, color = "#2563eb" }: { steps: { label: string; count: number }[]; color?: string }) {
  if (steps.length === 0) return <Empty />;
  const top = Math.max(1, steps[0].count);
  return (
    <div className="bg-white rounded-xl border border-slate-200 p-4 space-y-2">
      {steps.map((s, i) => {
        const pct = (s.count / top) * 100;
        const conv = i === 0 ? 100 : (s.count / steps[i - 1].count) * 100;
        return (
          <div key={i}>
            <div className="flex justify-between text-xs">
              <span className="text-slate-700">{s.label}</span>
              <span className="text-slate-500 font-mono">{s.count} {i > 0 && <span className="text-slate-400">· {conv.toFixed(0)}%</span>}</span>
            </div>
            <div className="h-3 bg-slate-100 rounded-md overflow-hidden mt-1">
              <div className="h-full rounded-md" style={{ width: `${pct}%`, background: color }} />
            </div>
          </div>
        );
      })}
    </div>
  );
}

function Empty() {
  return (
    <div className="bg-white rounded-xl border border-dashed border-slate-300 p-6 text-center text-sm text-slate-500">
      No data yet.
    </div>
  );
}
