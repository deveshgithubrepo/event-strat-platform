import { useEffect, useRef, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { chatApi } from "./api";
import type { ChatMessage, ThreadSummary } from "./types";
import { errorMessage } from "../common/api";

export default function Chat() {
  const { peerId } = useParams<{ peerId?: string }>();
  return peerId ? <Thread peerId={Number(peerId)} /> : <Inbox />;
}

function Inbox() {
  const [threads, setThreads] = useState<ThreadSummary[]>([]);
  const [err, setErr] = useState<string | null>(null);

  async function load() {
    try { setThreads(await chatApi.inbox()); }
    catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => {
    load();
    const t = setInterval(load, 6000);
    return () => clearInterval(t);
  }, []);

  return (
    <div>
      <h2 className="text-sm font-medium text-slate-600 uppercase tracking-wide mb-3">Messages</h2>
      {err && <div className="text-sm text-red-600 mb-2">{err}</div>}
      {threads.length === 0 && <div className="bg-white rounded-xl border border-dashed border-slate-300 p-6 text-center text-sm text-slate-500">
        No conversations yet — search the directory to start one.
      </div>}
      <div className="space-y-2">
        {threads.map(t => (
          <Link key={t.peerId} to={`/app/chat/${t.peerId}`} className="block bg-white rounded-xl border border-slate-200 p-3 hover:border-slate-300">
            <div className="flex justify-between items-center gap-2">
              <div className="min-w-0 flex-1">
                <div className="text-sm font-medium text-slate-800 truncate">{t.peerName}</div>
                {t.lastMessage && <div className="text-xs text-slate-500 truncate">{t.lastMessage}</div>}
              </div>
              <div className="text-right">
                <div className="text-[10px] text-slate-400">{new Date(t.lastAt).toLocaleString([], { hour: "2-digit", minute: "2-digit" })}</div>
                {t.unread > 0 && <span className="inline-block mt-1 bg-brand-600 text-white text-[10px] font-semibold rounded-full px-1.5 py-0.5">{t.unread}</span>}
              </div>
            </div>
          </Link>
        ))}
      </div>
    </div>
  );
}

function Thread({ peerId }: { peerId: number }) {
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [body, setBody] = useState("");
  const [err, setErr] = useState<string | null>(null);
  const [sending, setSending] = useState(false);
  const cursorRef = useRef<string>(new Date().toISOString());
  const bottomRef = useRef<HTMLDivElement | null>(null);

  async function loadInitial() {
    try {
      const all = await chatApi.thread(peerId);
      setMessages(all);
      cursorRef.current = new Date().toISOString();
      setTimeout(() => bottomRef.current?.scrollIntoView({ behavior: "auto" }), 0);
    } catch (e) { setErr(errorMessage(e)); }
  }

  useEffect(() => {
    loadInitial();
    // Poll every 3s for new messages from this peer
    const t = setInterval(async () => {
      try {
        const res = await chatApi.poll(cursorRef.current);
        cursorRef.current = res.now;
        const newOnes = res.messages.filter(m => m.senderId === peerId);
        if (newOnes.length > 0) {
          setMessages(prev => [...prev, ...newOnes]);
          setTimeout(() => bottomRef.current?.scrollIntoView({ behavior: "smooth" }), 0);
        }
      } catch { /* swallow polling errors */ }
    }, 3000);
    return () => clearInterval(t);
  }, [peerId]);

  async function send() {
    if (!body.trim() || sending) return;
    setSending(true); setErr(null);
    try {
      const m = await chatApi.send(peerId, body.trim());
      setMessages(prev => [...prev, m]);
      setBody("");
      setTimeout(() => bottomRef.current?.scrollIntoView({ behavior: "smooth" }), 0);
    } catch (e) { setErr(errorMessage(e)); }
    finally { setSending(false); }
  }

  const peerName = messages.find(m => m.senderId === peerId)?.senderName ?? `User ${peerId}`;

  return (
    <div className="flex flex-col h-[calc(100vh-180px)]">
      <div className="flex items-center gap-2 mb-3">
        <Link to="/app/chat" className="text-sm text-brand-600">← Back</Link>
        <h2 className="text-sm font-medium text-slate-800 ml-2">{peerName}</h2>
      </div>

      <div className="flex-1 overflow-y-auto space-y-2 pb-2">
        {messages.length === 0 && <div className="text-sm text-slate-500 text-center py-8">Say hi 👋</div>}
        {messages.map(m => (
          <div key={m.id} className={`flex ${m.mine ? "justify-end" : "justify-start"}`}>
            <div className={`max-w-[80%] rounded-2xl px-3 py-2 text-sm ${
              m.mine ? "bg-brand-600 text-white rounded-br-md" : "bg-white border border-slate-200 text-slate-800 rounded-bl-md"
            }`}>
              <div className="whitespace-pre-line break-words">{m.body}</div>
              <div className={`text-[10px] mt-0.5 ${m.mine ? "text-white/70" : "text-slate-400"}`}>
                {new Date(m.sentAt).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })}
              </div>
            </div>
          </div>
        ))}
        <div ref={bottomRef} />
      </div>

      {err && <div className="text-sm text-red-600 mb-2">{err}</div>}

      <form onSubmit={e => { e.preventDefault(); send(); }} className="flex gap-2">
        <input value={body} onChange={e => setBody(e.target.value)} placeholder="Type a message…"
          className="flex-1 rounded-full border border-slate-300 px-4 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500" />
        <button disabled={!body.trim() || sending} className="bg-brand-600 hover:bg-brand-700 disabled:opacity-40 text-white text-sm rounded-full px-4">
          Send
        </button>
      </form>
    </div>
  );
}
