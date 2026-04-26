import { FormEvent, useState } from "react";
import { useNavigate } from "react-router-dom";
import { otpApi } from "./api";
import { errorMessage } from "../common/api";
import { useAuth } from "../auth/AuthContext";

export default function OtpLogin() {
  const navigate = useNavigate();
  const auth = useAuth();
  const [step, setStep] = useState<"email" | "code">("email");
  const [email, setEmail] = useState("");
  const [code, setCode] = useState("");
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const [hint, setHint] = useState<string | null>(null);

  async function requestCode(e: FormEvent) {
    e.preventDefault();
    setErr(null); setBusy(true);
    try {
      await otpApi.request(email);
      setStep("code");
      setHint("Check your inbox. (In dev, the code is also visible in the admin Notification log.)");
    } catch (e) { setErr(errorMessage(e)); }
    finally { setBusy(false); }
  }

  async function verify(e: FormEvent) {
    e.preventDefault();
    setErr(null); setBusy(true);
    try {
      await otpApi.verify(email, code);
      // Refresh auth context's user state by triggering a /me round-trip
      await auth.logout();   // clear any stale state
      window.location.href = "/app";  // force full reload so AuthProvider re-fetches with new tokens
    } catch (e) { setErr(errorMessage(e)); setBusy(false); }
  }

  return (
    <div className="min-h-screen flex items-center justify-center bg-gradient-to-br from-brand-600 to-slate-900 px-4">
      <div className="w-full max-w-sm bg-white rounded-2xl shadow-xl p-8">
        <h1 className="text-2xl font-semibold text-slate-800 mb-1">Attendee app</h1>
        <p className="text-sm text-slate-500 mb-6">Sign in with a one-time code sent to your email.</p>

        {step === "email" && (
          <form onSubmit={requestCode} className="space-y-3">
            <label className="block">
              <span className="text-sm font-medium text-slate-700">Email</span>
              <input type="email" required value={email} onChange={e => setEmail(e.target.value)}
                placeholder="you@example.com"
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 focus:outline-none focus:ring-2 focus:ring-brand-500" />
            </label>
            <button disabled={busy} className="w-full bg-brand-600 hover:bg-brand-700 disabled:opacity-50 text-white font-medium rounded-md py-2.5">
              {busy ? "Sending…" : "Send code"}
            </button>
          </form>
        )}

        {step === "code" && (
          <form onSubmit={verify} className="space-y-3">
            <p className="text-sm text-slate-600">Code sent to <span className="font-mono">{email}</span></p>
            {hint && <p className="text-xs text-slate-500 bg-slate-50 border border-slate-200 rounded-md p-2">{hint}</p>}
            <label className="block">
              <span className="text-sm font-medium text-slate-700">6-digit code</span>
              <input required value={code} onChange={e => setCode(e.target.value)}
                inputMode="numeric" pattern="[0-9]{4,10}" autoComplete="one-time-code"
                placeholder="123456" autoFocus
                className="mt-1 w-full text-center text-2xl tracking-[0.5em] font-mono rounded-md border border-slate-300 px-3 py-3 focus:outline-none focus:ring-2 focus:ring-brand-500" />
            </label>
            <button disabled={busy} className="w-full bg-brand-600 hover:bg-brand-700 disabled:opacity-50 text-white font-medium rounded-md py-2.5">
              {busy ? "Verifying…" : "Verify & sign in"}
            </button>
            <button type="button" onClick={() => { setStep("email"); setCode(""); }} className="w-full text-sm text-slate-500 hover:text-slate-700">
              Use a different email
            </button>
          </form>
        )}

        {err && <div className="mt-3 rounded-md bg-red-50 border border-red-200 px-3 py-2 text-sm text-red-700">{err}</div>}

        <div className="mt-6 text-center text-xs text-slate-400">
          <button onClick={() => navigate("/login")} className="hover:text-slate-600">Sign in with password instead</button>
        </div>
      </div>
    </div>
  );
}
