import { useEffect, useState } from "react";
import { attendeeApi, notificationsApi } from "./api";
import { errorMessage } from "../common/api";

interface Note {
  id: number; channel: string; subject?: string; status: string;
  relatedType?: string; relatedId?: string; sentAt?: string; createdAt: string;
}

export default function Notifications() {
  const [list, setList] = useState<Note[]>([]);
  const [err, setErr] = useState<string | null>(null);

  useEffect(() => {
    (async () => {
      try {
        const me = await attendeeApi.me();
        const notes = await notificationsApi.forMe(me.email);
        // Filter to only this user's email-channel + IN_APP notifications
        setList(notes.filter(n => n.channel === "EMAIL" || n.channel === "IN_APP" || n.channel === "SMS"));
      } catch (e) { setErr(errorMessage(e)); }
    })();
  }, []);

  return (
    <div>
      <h2 className="text-sm font-medium text-slate-600 uppercase tracking-wide mb-3">Notifications</h2>
      {err && <div className="text-sm text-red-600 mb-2">{err}</div>}
      {list.length === 0 && (
        <div className="bg-white rounded-xl border border-dashed border-slate-300 p-6 text-center text-sm text-slate-500">
          You're all caught up.
        </div>
      )}
      <div className="space-y-2">
        {list.map(n => (
          <div key={n.id} className="bg-white rounded-xl border border-slate-200 p-3">
            <div className="flex justify-between items-start gap-2">
              <div>
                <div className="text-sm font-medium text-slate-800">{n.subject ?? "(no subject)"}</div>
                <div className="text-xs text-slate-500">
                  {n.channel}{n.relatedType && ` · ${n.relatedType} #${n.relatedId}`}
                </div>
              </div>
              <div className="text-xs text-slate-400">
                {new Date(n.sentAt ?? n.createdAt).toLocaleString()}
              </div>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
