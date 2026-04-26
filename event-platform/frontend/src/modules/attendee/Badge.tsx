import { useEffect, useState } from "react";
import { attendeeApi } from "./api";
import type { AttendeeProfile } from "./types";
import { errorMessage } from "../common/api";

export default function Badge() {
  const [profile, setProfile] = useState<AttendeeProfile | null>(null);
  const [err, setErr] = useState<string | null>(null);

  useEffect(() => {
    attendeeApi.me().then(setProfile).catch(e => setErr(errorMessage(e)));
  }, []);

  if (err) return <div className="text-red-600 text-sm">{err}</div>;
  if (!profile) return <div className="text-slate-500 text-sm">Loading…</div>;

  return (
    <div className="flex flex-col items-center">
      <div className="w-full max-w-xs bg-white rounded-3xl shadow-xl overflow-hidden">
        <div className="bg-gradient-to-br from-brand-600 to-slate-800 text-white p-5 text-center">
          <div className="text-xs uppercase tracking-widest text-white/70">Event Pass</div>
          <div className="text-xl font-semibold mt-1">
            {(profile.firstName ?? "") + " " + (profile.lastName ?? "")}
          </div>
          {profile.headline && <div className="text-sm text-white/80 mt-1">{profile.headline}</div>}
        </div>
        <div className="bg-white p-6 flex flex-col items-center">
          <img src={profile.badgeImageUrl} alt="QR badge" className="w-56 h-56" />
          <div className="font-mono text-[10px] tracking-wide text-slate-400 mt-3 break-all text-center">
            {profile.badgeToken}
          </div>
        </div>
        <div className="bg-slate-50 px-5 py-3 text-center text-xs text-slate-500 border-t border-slate-200">
          Show this code at any gate to enter.
        </div>
      </div>
      <p className="text-xs text-slate-500 mt-4 text-center max-w-xs">
        Your badge is unique to you. Don't share it — anyone scanning it can check in as you.
      </p>
    </div>
  );
}
