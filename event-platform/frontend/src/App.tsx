import { Link, Navigate, Route, Routes, useLocation } from "react-router-dom";
import Login from "./modules/auth/Login";
import Signup from "./modules/auth/Signup";
import Dashboard from "./modules/auth/Dashboard";
import ProtectedRoute from "./modules/auth/ProtectedRoute";
import SiteList from "./modules/sites/SiteList";
import SiteEditor from "./modules/sites/SiteEditor";
import PageEditor from "./modules/sites/PageEditor";
import FormList from "./modules/forms/FormList";
import FormBuilder from "./modules/forms/FormBuilder";
import PublicFormPage from "./modules/public/PublicFormPage";
import PublicSitePage from "./modules/public/PublicSitePage";
import ExhibitorDashboard from "./modules/exhibitor/ExhibitorDashboard";
import ConferenceAdmin from "./modules/conference/ConferenceAdmin";
import CampaignAdmin from "./modules/campaigns/CampaignAdmin";
import SeatingManager from "./modules/seating/SeatingManager";
import TravelHub from "./modules/travel/TravelHub";
import WorkingBee from "./modules/ops/WorkingBee";
import AccessScanner from "./modules/ops/AccessScanner";
import OtpLogin from "./modules/attendee/OtpLogin";
import AttendeeShell from "./modules/attendee/AttendeeApp";
import AttendeeHome from "./modules/attendee/Home";
import AttendeeAgenda from "./modules/attendee/Agenda";
import AttendeeNetworking from "./modules/attendee/Networking";
import AttendeeChat from "./modules/attendee/Chat";
import AttendeeBadge from "./modules/attendee/Badge";
import AttendeeProfile from "./modules/attendee/Profile";
import AttendeeNotifications from "./modules/attendee/Notifications";
import AnalyticsDashboard from "./modules/analytics/AnalyticsDashboard";
import Assistant from "./modules/ai/Assistant";
import ContentTools from "./modules/ai/ContentTools";
import { useAuth } from "./modules/auth/AuthContext";

function AdminShell({ children }: { children: React.ReactNode }) {
  const { user, logout } = useAuth();
  const loc = useLocation();

  const groups: { label: string; items: { to: string; label: string }[] }[] = [
    { label: "Build", items: [
      { to: "/sites", label: "Sites" },
      { to: "/forms", label: "Forms" },
      { to: "/conference", label: "Conference" },
    ]},
    { label: "Operate", items: [
      { to: "/exhibitor", label: "Exhibitor" },
      { to: "/seating", label: "Seating" },
      { to: "/travel", label: "Travel" },
      { to: "/tasks", label: "Working Bee" },
      { to: "/access", label: "Access" },
    ]},
    { label: "Reach", items: [
      { to: "/campaigns", label: "Campaigns" },
    ]},
    { label: "Insights", items: [
      { to: "/analytics", label: "Analytics" },
      { to: "/ai", label: "AI" },
    ]},
  ];

  const isActive = (to: string) => to === "/" ? loc.pathname === "/" : loc.pathname.startsWith(to);

  return (
    <div className="min-h-screen">
      <header className="sticky top-0 z-20 backdrop-blur-md bg-white/85 border-b border-slate-200/70">
        <div className="max-w-7xl mx-auto px-6 h-14 flex items-center gap-4">
          <Link to="/" className="flex items-center gap-2 group">
            <span className="w-8 h-8 rounded-lg bg-gradient-to-br from-brand-600 to-indigo-700 flex items-center justify-center text-white shadow-sm">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round">
                <rect x="3" y="4" width="18" height="18" rx="3"/>
                <path d="M16 2v4M8 2v4M3 10h18"/>
              </svg>
            </span>
            <span className="font-semibold text-slate-800 group-hover:text-brand-700 hidden sm:block">Event Platform</span>
          </Link>

          <NavItem to="/" active={loc.pathname === "/"}>Dashboard</NavItem>

          <nav className="hidden lg:flex items-center gap-5 text-sm">
            {groups.map((g, i) => (
              <div key={g.label} className="flex items-center gap-1">
                {i > 0 && <span className="text-slate-300 mx-1">·</span>}
                {g.items.map(item => (
                  <NavItem key={item.to} to={item.to} active={isActive(item.to)}>{item.label}</NavItem>
                ))}
              </div>
            ))}
          </nav>

          <div className="flex-1" />

          <Link to="/app"
            className="hidden md:inline-flex items-center gap-1.5 text-xs font-medium text-slate-700 hover:text-brand-700 border border-slate-200 hover:border-brand-500/40 rounded-full px-3 py-1.5 bg-white/60">
            <span>Attendee app</span>
            <span className="text-slate-400">↗</span>
          </Link>

          {user && (
            <div className="flex items-center gap-2">
              <div className="hidden md:flex items-center gap-2 pl-3 border-l border-slate-200">
                <div className="w-8 h-8 rounded-full bg-gradient-to-br from-brand-500 to-indigo-600 flex items-center justify-center text-white text-xs font-semibold">
                  {(user.firstName?.[0] ?? user.email[0]).toUpperCase()}
                </div>
                <div className="text-xs leading-tight">
                  <div className="text-slate-700 font-medium">{user.firstName ?? user.email.split("@")[0]}</div>
                  <div className="text-slate-400">{user.roles[0]}</div>
                </div>
              </div>
              <button onClick={logout}
                title="Sign out"
                className="w-8 h-8 rounded-full border border-slate-200 hover:border-slate-300 text-slate-500 hover:text-slate-800 flex items-center justify-center">
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                  <path d="M9 21H5a2 2 0 01-2-2V5a2 2 0 012-2h4M16 17l5-5-5-5M21 12H9"/>
                </svg>
              </button>
            </div>
          )}
        </div>

        {/* Mobile / narrow viewport: scrollable nav row */}
        <div className="lg:hidden border-t border-slate-200/70 bg-white/60">
          <nav className="max-w-7xl mx-auto px-6 py-2 overflow-x-auto flex gap-3 text-sm">
            {groups.flatMap(g => g.items).map(item => (
              <NavItem key={item.to} to={item.to} active={isActive(item.to)}>{item.label}</NavItem>
            ))}
          </nav>
        </div>
      </header>
      <main>{children}</main>
    </div>
  );
}

function NavItem({ to, active, children }: { to: string; active: boolean; children: React.ReactNode }) {
  return (
    <Link to={to}
      className={`relative px-2.5 py-1.5 rounded-md text-sm whitespace-nowrap ${
        active ? "text-brand-700 font-medium" : "text-slate-600 hover:text-slate-900 hover:bg-slate-100/70"
      }`}>
      {children}
      {active && <span className="absolute left-2 right-2 -bottom-0.5 h-0.5 bg-brand-600 rounded-full" />}
    </Link>
  );
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/signup" element={<Signup />} />
      <Route path="/otp" element={<OtpLogin />} />

      {/* Public, no shell */}
      <Route path="/forms/public/:slug" element={<PublicFormPage />} />
      <Route path="/preview/:slug" element={<PublicSitePage />} />

      {/* Attendee app — mobile-first, separate shell */}
      <Route path="/app" element={<ProtectedRoute><AttendeeShell><AttendeeHome /></AttendeeShell></ProtectedRoute>} />
      <Route path="/app/agenda" element={<ProtectedRoute><AttendeeShell><AttendeeAgenda /></AttendeeShell></ProtectedRoute>} />
      <Route path="/app/network" element={<ProtectedRoute><AttendeeShell><AttendeeNetworking /></AttendeeShell></ProtectedRoute>} />
      <Route path="/app/chat" element={<ProtectedRoute><AttendeeShell><AttendeeChat /></AttendeeShell></ProtectedRoute>} />
      <Route path="/app/chat/:peerId" element={<ProtectedRoute><AttendeeShell><AttendeeChat /></AttendeeShell></ProtectedRoute>} />
      <Route path="/app/badge" element={<ProtectedRoute><AttendeeShell><AttendeeBadge /></AttendeeShell></ProtectedRoute>} />
      <Route path="/app/profile" element={<ProtectedRoute><AttendeeShell><AttendeeProfile /></AttendeeShell></ProtectedRoute>} />
      <Route path="/app/notifications" element={<ProtectedRoute><AttendeeShell><AttendeeNotifications /></AttendeeShell></ProtectedRoute>} />
      <Route path="/app/assistant" element={<ProtectedRoute><AttendeeShell><Assistant compact /></AttendeeShell></ProtectedRoute>} />

      {/* Admin shell */}
      <Route path="/" element={<ProtectedRoute><AdminShell><Dashboard /></AdminShell></ProtectedRoute>} />
      <Route path="/sites" element={<ProtectedRoute><AdminShell><SiteList /></AdminShell></ProtectedRoute>} />
      <Route path="/sites/:id" element={<ProtectedRoute><AdminShell><SiteEditor /></AdminShell></ProtectedRoute>} />
      <Route path="/sites/:siteId/pages/:pageId" element={<ProtectedRoute><AdminShell><PageEditor /></AdminShell></ProtectedRoute>} />
      <Route path="/forms" element={<ProtectedRoute><AdminShell><FormList /></AdminShell></ProtectedRoute>} />
      <Route path="/forms/:id" element={<ProtectedRoute><AdminShell><FormBuilder /></AdminShell></ProtectedRoute>} />
      <Route path="/exhibitor" element={<ProtectedRoute><AdminShell><ExhibitorDashboard /></AdminShell></ProtectedRoute>} />
      <Route path="/conference" element={<ProtectedRoute><AdminShell><ConferenceAdmin /></AdminShell></ProtectedRoute>} />
      <Route path="/campaigns" element={<ProtectedRoute><AdminShell><CampaignAdmin /></AdminShell></ProtectedRoute>} />
      <Route path="/seating" element={<ProtectedRoute><AdminShell><SeatingManager /></AdminShell></ProtectedRoute>} />
      <Route path="/travel" element={<ProtectedRoute><AdminShell><TravelHub /></AdminShell></ProtectedRoute>} />
      <Route path="/tasks" element={<ProtectedRoute><AdminShell><WorkingBee /></AdminShell></ProtectedRoute>} />
      <Route path="/access" element={<ProtectedRoute><AdminShell><AccessScanner /></AdminShell></ProtectedRoute>} />
      <Route path="/analytics" element={<ProtectedRoute><AdminShell><AnalyticsDashboard /></AdminShell></ProtectedRoute>} />
      <Route path="/ai" element={<ProtectedRoute><AdminShell><Assistant /></AdminShell></ProtectedRoute>} />
      <Route path="/ai/content" element={<ProtectedRoute><AdminShell><ContentTools /></AdminShell></ProtectedRoute>} />

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
