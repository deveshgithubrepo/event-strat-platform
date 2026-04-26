import { useState, ReactNode } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";

export default function AttendeeShell({ children }: { children: ReactNode }) {
  const loc = useLocation();
  const nav = useNavigate();
  const { user, logout } = useAuth();
  const [menuOpen, setMenuOpen] = useState(false);

  const tabs: { to: string; label: string; icon: string }[] = [
    { to: "/app",            label: "Home",       icon: "🏠" },
    { to: "/app/agenda",     label: "Agenda",     icon: "📅" },
    { to: "/app/network",    label: "Network",    icon: "🤝" },
    { to: "/app/chat",       label: "Chat",       icon: "💬" },
    { to: "/app/badge",      label: "Badge",      icon: "🎟️" },
  ];

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col">
      <header className="sticky top-0 z-10 bg-white border-b border-slate-200">
        <div className="max-w-md mx-auto px-4 h-14 flex items-center justify-between">
          <Link to="/app" className="font-semibold text-slate-800">Event App</Link>
          <button onClick={() => setMenuOpen(!menuOpen)} className="text-sm text-slate-500 hover:text-slate-800">
            ☰
          </button>
        </div>
        {menuOpen && (
          <div className="max-w-md mx-auto px-4 py-3 border-t border-slate-200 text-sm space-y-2">
            <div className="text-xs text-slate-500">{user?.email}</div>
            <Link to="/app/profile" onClick={() => setMenuOpen(false)} className="block text-slate-700 hover:text-brand-700">My profile</Link>
            <Link to="/app/notifications" onClick={() => setMenuOpen(false)} className="block text-slate-700 hover:text-brand-700">Notifications</Link>
            <button onClick={async () => { await logout(); nav("/otp"); }} className="block text-red-600 hover:text-red-700">Sign out</button>
          </div>
        )}
      </header>

      <main className="flex-1 max-w-md mx-auto w-full px-4 py-4 pb-24">
        {children}
      </main>

      <Link to="/app/assistant"
        className="fixed bottom-20 right-4 z-20 bg-brand-600 hover:bg-brand-700 text-white rounded-full w-12 h-12 flex items-center justify-center shadow-lg text-xl"
        aria-label="Open AI assistant">
        🤖
      </Link>

      <nav className="fixed bottom-0 inset-x-0 bg-white border-t border-slate-200 z-10">
        <div className="max-w-md mx-auto grid grid-cols-5">
          {tabs.map(t => {
            const active = loc.pathname === t.to || (t.to !== "/app" && loc.pathname.startsWith(t.to));
            return (
              <Link key={t.to} to={t.to}
                className={`flex flex-col items-center justify-center py-2.5 text-[10px] ${active ? "text-brand-700" : "text-slate-500"}`}>
                <span className="text-lg leading-none">{t.icon}</span>
                <span className={`mt-0.5 ${active ? "font-medium" : ""}`}>{t.label}</span>
              </Link>
            );
          })}
        </div>
      </nav>
    </div>
  );
}
