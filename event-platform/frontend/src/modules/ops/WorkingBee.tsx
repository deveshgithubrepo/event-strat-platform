import { FormEvent, useEffect, useState } from "react";
import { tasksApi } from "./api";
import type { StaffTask, TaskBoardSummary, TaskCategory, TaskPriority, TaskStatus } from "./api";
import { errorMessage } from "../common/api";

const STATUSES: TaskStatus[] = ["TODO", "IN_PROGRESS", "BLOCKED", "DONE", "CANCELLED"];
const CATEGORIES: TaskCategory[] = ["SETUP", "BREAKDOWN", "AV", "SECURITY", "MEDICAL", "GUEST_SERVICES", "LOGISTICS", "OTHER"];
const PRIORITIES: TaskPriority[] = ["LOW", "NORMAL", "HIGH", "URGENT"];

export default function WorkingBee() {
  const [tab, setTab] = useState<"board" | "mine">("board");
  return (
    <div className="max-w-6xl mx-auto px-6 py-8">
      <h1 className="text-2xl font-semibold text-slate-800 mb-1">Working Bee</h1>
      <p className="text-sm text-slate-500 mb-6">Field-ops task management for event staff.</p>
      <div className="border-b border-slate-200 mb-6 flex gap-6">
        {(["board", "mine"] as const).map(t => (
          <button key={t} onClick={() => setTab(t)}
            className={`pb-3 text-sm font-medium ${tab === t ? "text-brand-700 border-b-2 border-brand-600" : "text-slate-500"}`}>
            {t === "board" ? "Board" : "My tasks"}
          </button>
        ))}
      </div>
      {tab === "board" ? <Board /> : <MyTasks />}
    </div>
  );
}

function Board() {
  const [tasks, setTasks] = useState<StaffTask[]>([]);
  const [summary, setSummary] = useState<TaskBoardSummary | null>(null);
  const [creating, setCreating] = useState(false);
  const [err, setErr] = useState<string | null>(null);

  async function load() {
    try {
      const [t, s] = await Promise.all([tasksApi.list(), tasksApi.summary()]);
      setTasks(t); setSummary(s);
    } catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { load(); }, []);

  async function setStatus(t: StaffTask, status: TaskStatus) {
    try { await tasksApi.update(t.id, { status }); load(); }
    catch (e) { setErr(errorMessage(e)); }
  }

  async function autoAssign(t: StaffTask) {
    try { await tasksApi.autoAssign(t.id); load(); }
    catch (e) { setErr(errorMessage(e)); }
  }

  async function remove(id: number) {
    if (!confirm("Delete this task?")) return;
    try { await tasksApi.remove(id); load(); }
    catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <div>
      {summary && (
        <div className="grid grid-cols-2 md:grid-cols-5 gap-3 mb-6">
          <Metric label="To do"        value={summary.todo}        color="bg-slate-50 text-slate-700" />
          <Metric label="In progress"  value={summary.inProgress}  color="bg-amber-50 text-amber-700" />
          <Metric label="Blocked"      value={summary.blocked}     color="bg-red-50 text-red-700" />
          <Metric label="Done"         value={summary.done}        color="bg-emerald-50 text-emerald-700" />
          <Metric label="Cancelled"    value={summary.cancelled}   color="bg-slate-50 text-slate-500" />
        </div>
      )}

      <div className="flex justify-end mb-3">
        <button onClick={() => setCreating(!creating)} className="bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-1.5">
          {creating ? "Cancel" : "+ New task"}
        </button>
      </div>
      {creating && <NewTaskForm onSaved={() => { setCreating(false); load(); }} />}

      {err && <div className="mb-3 text-sm text-red-600">{err}</div>}

      <div className="grid grid-cols-1 lg:grid-cols-5 gap-3">
        {STATUSES.map(s => (
          <Column key={s} status={s}
            tasks={tasks.filter(t => t.status === s)}
            onSetStatus={setStatus}
            onAutoAssign={autoAssign}
            onDelete={remove} />
        ))}
      </div>
    </div>
  );
}

function Column({ status, tasks, onSetStatus, onAutoAssign, onDelete }: {
  status: TaskStatus; tasks: StaffTask[];
  onSetStatus: (t: StaffTask, s: TaskStatus) => void;
  onAutoAssign: (t: StaffTask) => void;
  onDelete: (id: number) => void;
}) {
  return (
    <div>
      <div className="text-xs uppercase tracking-wide text-slate-500 mb-2">{status} · {tasks.length}</div>
      <div className="space-y-2">
        {tasks.length === 0 && <div className="text-xs text-slate-400 italic">empty</div>}
        {tasks.map(t => (
          <div key={t.id} className="bg-white border border-slate-200 rounded-lg p-3">
            <div className="flex justify-between items-start gap-2">
              <div className="font-medium text-sm text-slate-800">{t.title}</div>
              <PriorityBadge priority={t.priority} />
            </div>
            {t.description && <p className="text-xs text-slate-600 mt-1 line-clamp-2">{t.description}</p>}
            <div className="text-[10px] text-slate-500 mt-2 space-y-0.5">
              {t.category && <div>{t.category}</div>}
              {t.location && <div>📍 {t.location}</div>}
              {t.dueAt && <div>⏰ {new Date(t.dueAt).toLocaleString()}</div>}
              {t.assigneeName && <div>👤 {t.assigneeName}</div>}
            </div>
            <div className="flex flex-wrap gap-1 mt-2">
              {!t.assigneeId && <button onClick={() => onAutoAssign(t)} className="text-[10px] bg-brand-600 hover:bg-brand-700 text-white rounded px-2 py-0.5">Auto-assign</button>}
              {STATUSES.filter(s => s !== status && s !== "CANCELLED").map(s => (
                <button key={s} onClick={() => onSetStatus(t, s)} className="text-[10px] border border-slate-300 hover:border-slate-400 rounded px-2 py-0.5">→ {s.replace("_", " ")}</button>
              ))}
              <button onClick={() => onDelete(t.id)} className="text-[10px] text-red-600 hover:text-red-700 ml-auto">×</button>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}

function PriorityBadge({ priority }: { priority: TaskPriority }) {
  const map: Record<TaskPriority, string> = {
    URGENT: "bg-red-50 text-red-700 border-red-200",
    HIGH:   "bg-amber-50 text-amber-700 border-amber-200",
    NORMAL: "bg-slate-50 text-slate-600 border-slate-200",
    LOW:    "bg-slate-50 text-slate-500 border-slate-200",
  };
  return <span className={`text-[10px] px-1.5 py-0.5 rounded-full border ${map[priority]}`}>{priority}</span>;
}

function Metric({ label, value, color }: { label: string; value: number; color: string }) {
  return (
    <div className={`rounded-lg border border-slate-200 p-3 ${color}`}>
      <div className="text-xs uppercase tracking-wide opacity-70">{label}</div>
      <div className="text-2xl font-semibold mt-1">{value}</div>
    </div>
  );
}

function NewTaskForm({ onSaved }: { onSaved: () => void }) {
  const [draft, setDraft] = useState({
    title: "", description: "", category: "OTHER" as TaskCategory,
    priority: "NORMAL" as TaskPriority,
    assigneeId: "" as number | "", location: "", dueAt: "",
  });
  const [err, setErr] = useState<string | null>(null);

  async function submit(e: FormEvent) {
    e.preventDefault();
    try {
      await tasksApi.create({
        title: draft.title, description: draft.description || undefined,
        category: draft.category, priority: draft.priority,
        assigneeId: draft.assigneeId === "" ? undefined : Number(draft.assigneeId),
        location: draft.location || undefined,
        dueAt: draft.dueAt ? new Date(draft.dueAt).toISOString() : undefined,
      });
      onSaved();
    } catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <form onSubmit={submit} className="bg-white border border-slate-200 rounded-lg p-4 mb-4 grid grid-cols-1 md:grid-cols-3 gap-2">
      <input required placeholder="Title" value={draft.title} onChange={e => setDraft({ ...draft, title: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm md:col-span-3" />
      <textarea rows={2} placeholder="Description" value={draft.description} onChange={e => setDraft({ ...draft, description: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm md:col-span-3" />
      <select value={draft.category} onChange={e => setDraft({ ...draft, category: e.target.value as TaskCategory })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm bg-white">
        {CATEGORIES.map(c => <option key={c}>{c}</option>)}
      </select>
      <select value={draft.priority} onChange={e => setDraft({ ...draft, priority: e.target.value as TaskPriority })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm bg-white">
        {PRIORITIES.map(p => <option key={p}>{p}</option>)}
      </select>
      <input type="number" placeholder="Assignee user id (optional)" value={draft.assigneeId} onChange={e => setDraft({ ...draft, assigneeId: e.target.value === "" ? "" : Number(e.target.value) })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
      <input placeholder="Location" value={draft.location} onChange={e => setDraft({ ...draft, location: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm md:col-span-2" />
      <input type="datetime-local" value={draft.dueAt} onChange={e => setDraft({ ...draft, dueAt: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1.5 text-sm" />
      {err && <div className="md:col-span-3 text-sm text-red-600">{err}</div>}
      <button className="md:col-span-3 bg-brand-600 hover:bg-brand-700 text-white text-sm rounded-md px-3 py-1.5">Create task</button>
    </form>
  );
}

function MyTasks() {
  const [list, setList] = useState<StaffTask[]>([]);
  const [err, setErr] = useState<string | null>(null);

  async function load() {
    try { setList(await tasksApi.mine()); }
    catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { load(); }, []);

  async function setStatus(t: StaffTask, status: TaskStatus) {
    try {
      const completionNotes = status === "DONE" ? prompt("Completion notes (optional)") ?? undefined : undefined;
      await tasksApi.update(t.id, { status, completionNotes });
      load();
    } catch (e) { setErr(errorMessage(e)); }
  }

  return (
    <div>
      {err && <div className="mb-3 text-sm text-red-600">{err}</div>}
      <div className="space-y-2">
        {list.length === 0 && <div className="text-slate-500">No tasks assigned to you.</div>}
        {list.map(t => (
          <div key={t.id} className="bg-white border border-slate-200 rounded-lg p-4">
            <div className="flex justify-between items-start gap-3">
              <div>
                <div className="font-medium text-slate-800">{t.title}</div>
                <div className="text-xs text-slate-500">
                  {t.category} · {t.priority}
                  {t.location && ` · 📍 ${t.location}`}
                  {t.dueAt && ` · ⏰ ${new Date(t.dueAt).toLocaleString()}`}
                </div>
                {t.description && <p className="text-sm text-slate-600 mt-2">{t.description}</p>}
              </div>
              <span className="text-xs px-2 py-0.5 rounded-full border border-slate-200 bg-slate-50">{t.status}</span>
            </div>
            <div className="flex gap-1 mt-3">
              {t.status === "TODO" && <button onClick={() => setStatus(t, "IN_PROGRESS")} className="text-xs bg-brand-600 hover:bg-brand-700 text-white rounded-md px-2 py-1">Start</button>}
              {t.status === "IN_PROGRESS" && <button onClick={() => setStatus(t, "DONE")} className="text-xs bg-emerald-600 hover:bg-emerald-700 text-white rounded-md px-2 py-1">Done</button>}
              {(t.status === "TODO" || t.status === "IN_PROGRESS") && <button onClick={() => setStatus(t, "BLOCKED")} className="text-xs border border-slate-300 hover:border-slate-400 rounded-md px-2 py-1">Block</button>}
              {t.status === "BLOCKED" && <button onClick={() => setStatus(t, "IN_PROGRESS")} className="text-xs bg-brand-600 hover:bg-brand-700 text-white rounded-md px-2 py-1">Unblock</button>}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
