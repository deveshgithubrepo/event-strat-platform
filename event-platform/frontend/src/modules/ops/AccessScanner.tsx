import { FormEvent, useEffect, useState } from "react";
import { accessApi } from "./api";
import type { AccessLog, ScanResult } from "./api";
import { errorMessage } from "../common/api";

export default function AccessScanner() {
  const [token, setToken] = useState(""); const [gate, setGate] = useState("Main entrance");
  const [last, setLast] = useState<ScanResult | null>(null);
  const [logs, setLogs] = useState<AccessLog[]>([]);
  const [err, setErr] = useState<string | null>(null);

  async function loadLogs() {
    try { setLogs(await accessApi.logs()); }
    catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { loadLogs(); }, []);

  async function scan(e: FormEvent) {
    e.preventDefault();
    setErr(null);
    try {
      const result = await accessApi.scan(token.trim(), gate || undefined);
      setLast(result);
      setToken("");
      loadLogs();
    } catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <div className="max-w-5xl mx-auto px-6 py-8">
      <h1 className="text-2xl font-semibold text-slate-800 mb-1">Access scanner</h1>
      <p className="text-sm text-slate-500 mb-6">Scan an exhibitor pass QR token to grant or deny entry. Every scan is logged.</p>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div>
          <form onSubmit={scan} className="bg-white border border-slate-200 rounded-lg p-5 space-y-3">
            <div>
              <div className="text-xs uppercase tracking-wide text-slate-500 mb-1">Gate</div>
              <input value={gate} onChange={e => setGate(e.target.value)} className="w-full border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
            </div>
            <div>
              <div className="text-xs uppercase tracking-wide text-slate-500 mb-1">Pass token</div>
              <input autoFocus required value={token} onChange={e => setToken(e.target.value)}
                placeholder="Paste or type PASS-…"
                className="w-full font-mono border border-slate-300 rounded-md px-2 py-2 text-sm" />
            </div>
            <button className="w-full bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md py-2">Scan</button>
            {err && <div className="text-sm text-red-600">{err}</div>}
          </form>

          {last && (
            <div className={`mt-4 rounded-lg border p-5 ${last.granted ? "bg-emerald-50 border-emerald-200" : "bg-red-50 border-red-200"}`}>
              <div className={`text-2xl font-semibold ${last.granted ? "text-emerald-800" : "text-red-800"}`}>
                {last.granted ? "✓ ACCESS GRANTED" : "✗ ACCESS DENIED"}
              </div>
              <div className="text-sm text-slate-700 mt-2">{last.reason}</div>
              {last.log.holderName && (
                <div className="text-sm text-slate-700 mt-2">
                  <span className="text-slate-500">Holder:</span> {last.log.holderName} · {last.log.holderRole}
                </div>
              )}
              <div className="text-xs text-slate-500 mt-2 font-mono">{last.log.qrToken}</div>
            </div>
          )}
        </div>

        <div>
          <h2 className="text-sm font-medium text-slate-600 uppercase tracking-wide mb-3">Recent scans</h2>
          <div className="space-y-2">
            {logs.length === 0 && <div className="text-sm text-slate-500">No scans yet.</div>}
            {logs.map(l => (
              <div key={l.id} className="bg-white border border-slate-200 rounded-md px-3 py-2 flex justify-between items-center text-sm">
                <div>
                  <div className="font-medium text-slate-800">
                    {l.holderName ?? "—"} <span className="text-slate-400 font-mono text-xs">{l.qrToken}</span>
                  </div>
                  <div className="text-xs text-slate-500">{new Date(l.scannedAt).toLocaleString()} · {l.gate ?? "—"}{l.scannedByName && ` · by ${l.scannedByName}`}</div>
                  {!l.granted && <div className="text-xs text-red-600">{l.reason}</div>}
                </div>
                <span className={`text-xs px-2 py-0.5 rounded-full border ${l.granted ? "bg-emerald-50 text-emerald-700 border-emerald-200" : "bg-red-50 text-red-700 border-red-200"}`}>
                  {l.granted ? "GRANTED" : "DENIED"}
                </span>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
