import { FormEvent, useEffect, useRef, useState } from "react";
import { aiApi } from "./api";
import type { ChatTurn } from "./api";
import { errorMessage } from "../common/api";

export default function Assistant({ compact = false }: { compact?: boolean }) {
  const [history, setHistory] = useState<ChatTurn[]>([]);
  const [input, setInput] = useState("");
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const [live, setLive] = useState<boolean | null>(null);
  const bottomRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => { bottomRef.current?.scrollIntoView({ behavior: "smooth" }); }, [history]);

  async function send(e: FormEvent) {
    e.preventDefault();
    const text = input.trim();
    if (!text || busy) return;
    setBusy(true); setErr(null);
    const next: ChatTurn[] = [...history, { role: "user", content: text }];
    setHistory(next);
    setInput("");
    try {
      const res = await aiApi.chat(text, next);
      setHistory(prev => [...prev, { role: "assistant", content: res.reply }]);
      setLive(res.live);
    } catch (e) { setErr(errorMessage(e)); }
    finally { setBusy(false); }
  }

  return (
    <div className={compact ? "" : "max-w-3xl mx-auto px-6 py-6"}>
      {!compact && (
        <div className="flex justify-between items-end mb-4">
          <div>
            <h1 className="text-2xl font-semibold text-slate-800">AI Assistant</h1>
            <p className="text-sm text-slate-500">
              Ask anything about the event{live === false && <> · <span className="text-amber-700">demo mode (no API key)</span></>}
              {live === true && <> · <span className="text-emerald-700">live</span></>}
            </p>
          </div>
          {history.length > 0 && (
            <button onClick={() => setHistory([])} className="text-xs text-slate-500 hover:text-slate-700">Clear</button>
          )}
        </div>
      )}

      <div className={`flex flex-col ${compact ? "h-[500px]" : "h-[calc(100vh-220px)] min-h-[400px]"} bg-white rounded-xl border border-slate-200`}>
        <div className="flex-1 overflow-y-auto p-4 space-y-3">
          {history.length === 0 && (
            <div className="text-center py-8">
              <div className="text-4xl mb-2">🤖</div>
              <p className="text-sm text-slate-600">How can I help you today?</p>
              <div className="mt-4 flex flex-wrap gap-2 justify-center">
                {["What sessions should I attend?", "How do I find people working in AI?", "Where's my booth?"].map(q => (
                  <button key={q} onClick={() => setInput(q)}
                    className="text-xs border border-slate-200 hover:border-slate-300 rounded-full px-3 py-1 text-slate-700">
                    {q}
                  </button>
                ))}
              </div>
            </div>
          )}
          {history.map((m, i) => (
            <div key={i} className={`flex ${m.role === "user" ? "justify-end" : "justify-start"}`}>
              <div className={`max-w-[80%] rounded-2xl px-3 py-2 text-sm whitespace-pre-line ${
                m.role === "user" ? "bg-brand-600 text-white rounded-br-md" : "bg-slate-100 text-slate-800 rounded-bl-md"
              }`}>{m.content}</div>
            </div>
          ))}
          {busy && (
            <div className="flex justify-start">
              <div className="bg-slate-100 rounded-2xl px-3 py-2 text-sm text-slate-500">Thinking…</div>
            </div>
          )}
          <div ref={bottomRef} />
        </div>

        {err && <div className="px-4 pb-2 text-sm text-red-600">{err}</div>}

        <form onSubmit={send} className="flex gap-2 p-3 border-t border-slate-200">
          <input value={input} onChange={e => setInput(e.target.value)} placeholder="Ask the assistant…"
            className="flex-1 rounded-full border border-slate-300 px-4 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500" />
          <button disabled={!input.trim() || busy} className="bg-brand-600 hover:bg-brand-700 disabled:opacity-40 text-white text-sm rounded-full px-4">
            Send
          </button>
        </form>
      </div>
    </div>
  );
}
