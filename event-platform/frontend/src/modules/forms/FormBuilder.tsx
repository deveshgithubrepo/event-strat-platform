import { useEffect, useMemo, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { fieldsApi, formsApi } from "./api";
import { FIELD_TYPES, FIELD_TYPES_WITH_OPTIONS } from "./types";
import type { FieldType, FormAnalytics, FormDef, FormFieldDef } from "./types";
import { errorMessage } from "../common/api";

export default function FormBuilder() {
  const { id } = useParams<{ id: string }>();
  const formId = Number(id);

  const [form, setForm] = useState<FormDef | null>(null);
  const [fields, setFields] = useState<FormFieldDef[]>([]);
  const [analytics, setAnalytics] = useState<FormAnalytics | null>(null);
  const [tab, setTab] = useState<"build" | "preview" | "submissions" | "settings">("build");
  const [activeId, setActiveId] = useState<number | null>(null);
  const [err, setErr] = useState<string | null>(null);

  async function refresh() {
    try {
      const [f, fs] = await Promise.all([formsApi.get(formId), fieldsApi.list(formId)]);
      setForm(f); setFields(fs);
      try { setAnalytics(await formsApi.analytics(formId)); } catch { /* analytics is best-effort */ }
    } catch (e) { setErr(errorMessage(e)); }
  }
  useEffect(() => { refresh(); }, [formId]);

  async function publishToggle() {
    if (!form) return;
    try {
      const next = form.status === "PUBLISHED" ? await formsApi.unpublish(formId) : await formsApi.publish(formId);
      setForm(next);
    } catch (e) { setErr(errorMessage(e)); }
  }

  async function addField(type: FieldType) {
    const fieldKey = prompt("Field key (alphanumeric, no spaces)");
    if (!fieldKey) return;
    const label = prompt("Field label", fieldKey);
    if (!label) return;
    try {
      await fieldsApi.create(formId, {
        type, fieldKey, label, step: 1, required: false,
        options: FIELD_TYPES_WITH_OPTIONS.includes(type) ? [{ label: "Option 1", value: "opt1" }] : [],
        validation: {},
        placeholder: null, helpText: null, conditional: null,
      });
      refresh();
    } catch (e) { setErr(errorMessage(e)); }
  }

  async function moveField(fid: number, dir: -1 | 1) {
    const idx = fields.findIndex(f => f.id === fid);
    const target = idx + dir;
    if (target < 0 || target >= fields.length) return;
    const next = [...fields];
    [next[idx], next[target]] = [next[target], next[idx]];
    setFields(next);
    try { await fieldsApi.reorder(formId, next.map(f => f.id)); }
    catch (e) { setErr(errorMessage(e)); refresh(); }
  }

  async function removeField(fid: number) {
    if (!confirm("Delete this field?")) return;
    try { await fieldsApi.remove(fid); refresh(); }
    catch (e) { setErr(errorMessage(e)); }
  }

  async function updateField(fid: number, patch: Partial<FormFieldDef>) {
    try {
      await fieldsApi.update(fid, patch);
      setFields(prev => prev.map(f => f.id === fid ? { ...f, ...patch } : f));
    } catch (e) { setErr(errorMessage(e)); }
  }

  if (!form) return <div className="p-6 text-slate-500">Loading…</div>;

  const active = fields.find(f => f.id === activeId);

  return (
    <div className="max-w-6xl mx-auto px-6 py-8">
      <Link to="/forms" className="text-sm text-brand-600 hover:underline">← All forms</Link>

      <div className="flex justify-between items-start mt-2 mb-6 gap-4">
        <div>
          <h1 className="text-2xl font-semibold text-slate-800">{form.name}</h1>
          <p className="text-sm text-slate-500">/{form.slug}</p>
        </div>
        <button onClick={publishToggle}
          className={`text-sm font-medium px-3 py-1.5 rounded-md text-white ${form.status === "PUBLISHED" ? "bg-amber-600 hover:bg-amber-700" : "bg-emerald-600 hover:bg-emerald-700"}`}>
          {form.status === "PUBLISHED" ? "Unpublish" : "Publish"}
        </button>
      </div>

      {err && <div className="mb-4 rounded-md bg-red-50 border border-red-200 px-3 py-2 text-sm text-red-700">{err}</div>}

      <div className="border-b border-slate-200 mb-6 flex gap-6">
        {(["build", "preview", "submissions", "settings"] as const).map(t => (
          <button key={t} onClick={() => setTab(t)}
            className={`pb-3 text-sm font-medium capitalize ${tab === t ? "text-brand-700 border-b-2 border-brand-600" : "text-slate-500"}`}>
            {t}
          </button>
        ))}
      </div>

      {tab === "build" && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div className="lg:col-span-2 space-y-3">
            <div className="flex justify-between items-center">
              <h2 className="text-sm font-medium text-slate-600 uppercase tracking-wide">Fields</h2>
              <select onChange={e => { if (e.target.value) { addField(e.target.value as FieldType); e.target.value = ""; } }}
                className="border border-slate-300 rounded-md text-sm px-2 py-1 bg-white">
                <option value="">+ Add field…</option>
                {FIELD_TYPES.map(t => <option key={t} value={t}>{t}</option>)}
              </select>
            </div>
            {fields.length === 0 && (
              <div className="bg-white border border-dashed border-slate-300 rounded-lg p-6 text-center text-slate-500 text-sm">
                No fields yet. Add one to start building this form.
              </div>
            )}
            {fields.map((f, i) => (
              <div key={f.id} onClick={() => setActiveId(f.id)}
                className={`bg-white border rounded-lg p-4 cursor-pointer transition ${activeId === f.id ? "border-brand-500 ring-1 ring-brand-500" : "border-slate-200 hover:border-slate-300"}`}>
                <div className="flex justify-between items-center">
                  <div>
                    <div className="text-xs font-mono uppercase text-slate-500">{f.type}{f.required && " · required"}</div>
                    <div className="text-sm font-medium text-slate-800 mt-0.5">{f.label} <span className="text-slate-400 font-mono text-xs">({f.fieldKey})</span></div>
                  </div>
                  <div className="flex gap-1">
                    <button onClick={e => { e.stopPropagation(); moveField(f.id, -1); }} disabled={i === 0} className="text-slate-400 hover:text-slate-600 disabled:opacity-30 px-2">▲</button>
                    <button onClick={e => { e.stopPropagation(); moveField(f.id, 1); }} disabled={i === fields.length - 1} className="text-slate-400 hover:text-slate-600 disabled:opacity-30 px-2">▼</button>
                    <button onClick={e => { e.stopPropagation(); removeField(f.id); }} className="text-xs text-red-600 hover:text-red-700 ml-2">✕</button>
                  </div>
                </div>
              </div>
            ))}
          </div>
          <aside className="lg:col-span-1">
            <div className="bg-white border border-slate-200 rounded-lg p-4 sticky top-6">
              <h3 className="text-sm font-medium text-slate-600 uppercase tracking-wide mb-3">Field properties</h3>
              {!active && <div className="text-sm text-slate-500">Select a field to edit it.</div>}
              {active && <FieldEditor key={active.id} field={active} fields={fields} onSave={p => updateField(active.id, p)} />}
            </div>
          </aside>
        </div>
      )}

      {tab === "preview" && <PreviewPane fields={fields} />}
      {tab === "submissions" && <SubmissionsTab formId={formId} fields={fields} analytics={analytics} />}
      {tab === "settings" && <SettingsTab form={form} onChange={setForm} />}
    </div>
  );
}

function FieldEditor({ field, fields, onSave }: {
  field: FormFieldDef;
  fields: FormFieldDef[];
  onSave: (p: Partial<FormFieldDef>) => void;
}) {
  const [draft, setDraft] = useState({
    label: field.label,
    placeholder: field.placeholder ?? "",
    helpText: field.helpText ?? "",
    required: field.required,
    options: JSON.stringify(field.options, null, 2),
    validation: JSON.stringify(field.validation, null, 2),
    conditionalEnabled: !!field.conditional,
    conditionalField: field.conditional?.field ?? "",
    conditionalEquals: field.conditional?.equals ?? "",
  });
  const [err, setErr] = useState<string | null>(null);
  const showOptions = FIELD_TYPES_WITH_OPTIONS.includes(field.type);
  const otherFields = useMemo(() => fields.filter(f => f.id !== field.id), [fields, field.id]);

  function save() {
    try {
      const patch: Partial<FormFieldDef> = {
        label: draft.label,
        placeholder: draft.placeholder || null,
        helpText: draft.helpText || null,
        required: draft.required,
        validation: JSON.parse(draft.validation || "{}"),
        conditional: draft.conditionalEnabled
          ? { field: draft.conditionalField, equals: draft.conditionalEquals }
          : null,
      };
      if (showOptions) patch.options = JSON.parse(draft.options || "[]");
      setErr(null);
      onSave(patch);
    } catch (e) {
      setErr("Invalid JSON: " + (e as Error).message);
    }
  }

  return (
    <div className="space-y-3 text-sm">
      <Field label="Label">
        <input className="w-full border border-slate-300 rounded-md px-2 py-1" value={draft.label} onChange={e => setDraft({ ...draft, label: e.target.value })} />
      </Field>
      <Field label="Placeholder">
        <input className="w-full border border-slate-300 rounded-md px-2 py-1" value={draft.placeholder} onChange={e => setDraft({ ...draft, placeholder: e.target.value })} />
      </Field>
      <Field label="Help text">
        <input className="w-full border border-slate-300 rounded-md px-2 py-1" value={draft.helpText} onChange={e => setDraft({ ...draft, helpText: e.target.value })} />
      </Field>
      <label className="flex items-center gap-2 text-sm">
        <input type="checkbox" checked={draft.required} onChange={e => setDraft({ ...draft, required: e.target.checked })} />
        Required
      </label>

      {showOptions && (
        <Field label="Options (JSON)">
          <textarea rows={5} className="w-full font-mono text-xs border border-slate-300 rounded-md px-2 py-1" value={draft.options} onChange={e => setDraft({ ...draft, options: e.target.value })} />
        </Field>
      )}

      <Field label="Validation (JSON)">
        <textarea rows={4} className="w-full font-mono text-xs border border-slate-300 rounded-md px-2 py-1" value={draft.validation} onChange={e => setDraft({ ...draft, validation: e.target.value })} />
        <p className="text-xs text-slate-500 mt-1">e.g. {`{"minLength":2,"maxLength":120}`}</p>
      </Field>

      <div className="border-t pt-3">
        <label className="flex items-center gap-2">
          <input type="checkbox" checked={draft.conditionalEnabled} onChange={e => setDraft({ ...draft, conditionalEnabled: e.target.checked })} />
          Show only when…
        </label>
        {draft.conditionalEnabled && (
          <div className="mt-2 grid grid-cols-2 gap-2">
            <select value={draft.conditionalField} onChange={e => setDraft({ ...draft, conditionalField: e.target.value })} className="border border-slate-300 rounded-md px-2 py-1 bg-white">
              <option value="">field…</option>
              {otherFields.map(f => <option key={f.id} value={f.fieldKey}>{f.fieldKey}</option>)}
            </select>
            <input value={draft.conditionalEquals} onChange={e => setDraft({ ...draft, conditionalEquals: e.target.value })} placeholder="equals" className="border border-slate-300 rounded-md px-2 py-1" />
          </div>
        )}
      </div>

      {err && <div className="text-xs text-red-600">{err}</div>}
      <button onClick={save} className="w-full bg-brand-600 hover:bg-brand-700 text-white rounded-md px-3 py-2">Save field</button>
    </div>
  );
}

function PreviewPane({ fields }: { fields: FormFieldDef[] }) {
  const [values, setValues] = useState<Record<string, unknown>>({});
  return (
    <div className="bg-white border border-slate-200 rounded-lg p-6 max-w-xl">
      <h3 className="text-sm font-medium text-slate-600 uppercase tracking-wide mb-4">Preview</h3>
      <FormRenderer fields={fields as unknown as PublicFieldLike[]} values={values} onChange={setValues} />
      <pre className="mt-6 bg-slate-50 border border-slate-200 rounded-md p-3 text-xs overflow-auto">{JSON.stringify(values, null, 2)}</pre>
    </div>
  );
}

function SubmissionsTab({ formId, fields, analytics }: { formId: number; fields: FormFieldDef[]; analytics: FormAnalytics | null }) {
  const [submissions, setSubmissions] = useState<{ id: number; data: Record<string, unknown>; submittedAt: string }[]>([]);
  const [err, setErr] = useState<string | null>(null);
  useEffect(() => {
    formsApi.submissions(formId).then(setSubmissions).catch(e => setErr(errorMessage(e)));
  }, [formId]);
  const keys = fields.map(f => f.fieldKey);
  return (
    <div>
      {analytics && (
        <div className="grid grid-cols-3 gap-4 mb-6">
          <Stat label="Total submissions" value={analytics.totalSubmissions} />
          <Stat label="Last 24h" value={analytics.submissionsLast24h} />
          <Stat label="Last 7d" value={analytics.submissionsLast7d} />
        </div>
      )}
      {err && <div className="mb-4 rounded-md bg-red-50 border border-red-200 px-3 py-2 text-sm text-red-700">{err}</div>}
      <div className="bg-white border border-slate-200 rounded-lg overflow-x-auto">
        <table className="w-full text-sm">
          <thead className="text-xs uppercase tracking-wide text-slate-500 bg-slate-50">
            <tr>
              <th className="text-left py-2 px-3">Submitted</th>
              {keys.map(k => <th key={k} className="text-left py-2 px-3">{k}</th>)}
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {submissions.length === 0 && (
              <tr><td className="py-6 px-3 text-slate-500" colSpan={keys.length + 1}>No submissions yet.</td></tr>
            )}
            {submissions.map(s => (
              <tr key={s.id}>
                <td className="py-2 px-3 text-slate-600">{new Date(s.submittedAt).toLocaleString()}</td>
                {keys.map(k => <td key={k} className="py-2 px-3 text-slate-700">{formatVal(s.data[k])}</td>)}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

function SettingsTab({ form, onChange }: { form: FormDef; onChange: (f: FormDef) => void }) {
  const [draft, setDraft] = useState({
    name: form.name,
    description: form.description ?? "",
    successMessage: form.successMessage ?? "",
    multiStep: form.multiStep,
  });
  const [err, setErr] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  async function save() {
    setErr(null); setSaving(true);
    try {
      const next = await formsApi.update(form.id, draft as Partial<FormDef>);
      onChange(next);
    } catch (e) { setErr(errorMessage(e)); }
    finally { setSaving(false); }
  }

  return (
    <div className="bg-white border border-slate-200 rounded-lg p-5 max-w-xl space-y-4">
      <Field label="Name"><input className="w-full border border-slate-300 rounded-md px-2 py-1 text-sm" value={draft.name} onChange={e => setDraft({ ...draft, name: e.target.value })} /></Field>
      <Field label="Description"><textarea rows={3} className="w-full border border-slate-300 rounded-md px-2 py-1 text-sm" value={draft.description} onChange={e => setDraft({ ...draft, description: e.target.value })} /></Field>
      <Field label="Success message"><input className="w-full border border-slate-300 rounded-md px-2 py-1 text-sm" value={draft.successMessage} onChange={e => setDraft({ ...draft, successMessage: e.target.value })} /></Field>
      <label className="flex items-center gap-2 text-sm">
        <input type="checkbox" checked={draft.multiStep} onChange={e => setDraft({ ...draft, multiStep: e.target.checked })} />
        Multi-step form (group fields by step number)
      </label>
      {err && <div className="text-sm text-red-600">{err}</div>}
      <button onClick={save} disabled={saving} className="bg-brand-600 hover:bg-brand-700 disabled:opacity-50 text-white text-sm rounded-md px-4 py-2">
        {saving ? "Saving…" : "Save settings"}
      </button>
    </div>
  );
}

function Field({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <div>
      <div className="text-xs uppercase tracking-wide text-slate-500 mb-1">{label}</div>
      <div>{children}</div>
    </div>
  );
}

function Stat({ label, value }: { label: string; value: number | string }) {
  return (
    <div className="bg-white border border-slate-200 rounded-lg p-4">
      <div className="text-xs uppercase tracking-wide text-slate-500">{label}</div>
      <div className="text-2xl font-semibold text-slate-800 mt-1">{value}</div>
    </div>
  );
}

function formatVal(v: unknown): string {
  if (v == null) return "—";
  if (typeof v === "boolean") return v ? "✓" : "✗";
  if (Array.isArray(v)) return v.join(", ");
  if (typeof v === "object") return JSON.stringify(v);
  return String(v);
}

// Lightweight type used by the in-builder preview
type PublicFieldLike = {
  step: number; ord: number; type: FieldType; fieldKey: string;
  label: string; placeholder?: string | null; helpText?: string | null;
  required: boolean; options: { label: string; value: string }[];
  validation?: Record<string, unknown>;
  conditional?: { field: string; equals: string } | null;
};

export function FormRenderer({
  fields, values, onChange, disabled = false,
}: {
  fields: PublicFieldLike[];
  values: Record<string, unknown>;
  onChange: (v: Record<string, unknown>) => void;
  disabled?: boolean;
}) {
  function set(key: string, v: unknown) {
    onChange({ ...values, [key]: v });
  }
  function visible(f: PublicFieldLike) {
    if (!f.conditional) return true;
    return String(values[f.conditional.field]) === String(f.conditional.equals);
  }
  return (
    <div className="space-y-4">
      {fields.filter(visible).map(f => (
        <div key={f.fieldKey}>
          {f.type === "HEADING" ? <h3 className="text-base font-semibold text-slate-800">{f.label}</h3> :
           f.type === "PARAGRAPH" ? <p className="text-sm text-slate-600">{f.label}</p> : (
            <>
              <label className="block text-sm font-medium text-slate-700 mb-1">
                {f.label}{f.required && <span className="text-red-500"> *</span>}
              </label>
              {renderInput(f, values[f.fieldKey], v => set(f.fieldKey, v), disabled)}
              {f.helpText && <p className="text-xs text-slate-500 mt-1">{f.helpText}</p>}
            </>
          )}
        </div>
      ))}
    </div>
  );
}

function renderInput(f: PublicFieldLike, value: unknown, onChange: (v: unknown) => void, disabled: boolean) {
  const cls = "w-full border border-slate-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500";
  switch (f.type) {
    case "TEXT": case "EMAIL": case "URL": case "PHONE":
      return <input type={f.type === "EMAIL" ? "email" : f.type === "URL" ? "url" : f.type === "PHONE" ? "tel" : "text"}
        disabled={disabled} className={cls} placeholder={f.placeholder ?? ""}
        value={(value as string) ?? ""} onChange={e => onChange(e.target.value)} />;
    case "TEXTAREA":
      return <textarea rows={4} disabled={disabled} className={cls} placeholder={f.placeholder ?? ""} value={(value as string) ?? ""} onChange={e => onChange(e.target.value)} />;
    case "NUMBER":
      return <input type="number" disabled={disabled} className={cls} value={(value as number | string) ?? ""} onChange={e => onChange(e.target.value === "" ? "" : Number(e.target.value))} />;
    case "DATE":
      return <input type="date" disabled={disabled} className={cls} value={(value as string) ?? ""} onChange={e => onChange(e.target.value)} />;
    case "SELECT":
      return (
        <select disabled={disabled} className={cls + " bg-white"} value={(value as string) ?? ""} onChange={e => onChange(e.target.value)}>
          <option value="">— select —</option>
          {f.options.map(o => <option key={o.value} value={o.value}>{o.label}</option>)}
        </select>
      );
    case "RADIO":
      return (
        <div className="space-y-1">
          {f.options.map(o => (
            <label key={o.value} className="flex items-center gap-2 text-sm">
              <input type="radio" disabled={disabled} name={f.fieldKey} value={o.value}
                checked={value === o.value} onChange={() => onChange(o.value)} />
              {o.label}
            </label>
          ))}
        </div>
      );
    case "CHECKBOX":
      return (
        <label className="flex items-center gap-2 text-sm">
          <input type="checkbox" disabled={disabled} checked={!!value} onChange={e => onChange(e.target.checked)} />
          {f.placeholder || "Yes"}
        </label>
      );
    case "MULTI_CHECKBOX": {
      const arr = (Array.isArray(value) ? value : []) as string[];
      return (
        <div className="space-y-1">
          {f.options.map(o => (
            <label key={o.value} className="flex items-center gap-2 text-sm">
              <input type="checkbox" disabled={disabled} checked={arr.includes(o.value)}
                onChange={e => {
                  const next = e.target.checked ? [...arr, o.value] : arr.filter(v => v !== o.value);
                  onChange(next);
                }} />
              {o.label}
            </label>
          ))}
        </div>
      );
    }
    case "FILE":
      return <input type="file" disabled={disabled} className="text-sm" onChange={e => onChange(e.target.files?.[0]?.name ?? "")} />;
    default:
      return null;
  }
}
