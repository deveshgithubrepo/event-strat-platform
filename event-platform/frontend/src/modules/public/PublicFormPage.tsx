import { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import { publicFormsApi } from "../forms/api";
import type { PublicForm } from "../forms/types";
import { FormRenderer } from "../forms/FormBuilder";
import { errorMessage } from "../common/api";

export default function PublicFormPage() {
  const { slug } = useParams<{ slug: string }>();
  const [form, setForm] = useState<PublicForm | null>(null);
  const [values, setValues] = useState<Record<string, unknown>>({});
  const [step, setStep] = useState(1);
  const [submitting, setSubmitting] = useState(false);
  const [done, setDone] = useState(false);
  const [err, setErr] = useState<string | null>(null);

  useEffect(() => {
    if (!slug) return;
    publicFormsApi.get(slug).then(setForm).catch(e => setErr(errorMessage(e)));
  }, [slug]);

  if (err) return <div className="max-w-xl mx-auto p-6 text-red-600">{err}</div>;
  if (!form) return <div className="p-6 text-slate-500">Loading…</div>;

  const steps = Array.from(new Set(form.fields.map(f => f.step))).sort();
  const fieldsForStep = form.fields.filter(f => f.step === step);
  const isLast = step === steps[steps.length - 1];

  async function submit() {
    if (!slug) return;
    setSubmitting(true); setErr(null);
    try {
      await publicFormsApi.submit(slug, values);
      setDone(true);
    } catch (e) {
      setErr(errorMessage(e));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="min-h-screen bg-slate-50 py-12 px-4">
      <div className="max-w-xl mx-auto bg-white rounded-2xl border border-slate-200 shadow-sm p-8">
        <h1 className="text-2xl font-semibold text-slate-800">{form.name}</h1>
        {form.description && <p className="text-slate-600 mt-2">{form.description}</p>}

        {form.multiStep && (
          <div className="flex items-center gap-2 mt-4 text-xs text-slate-500">
            {steps.map(s => (
              <span key={s} className={`px-2 py-0.5 rounded-full border ${s === step ? "bg-brand-50 text-brand-700 border-brand-500/30" : "border-slate-200"}`}>
                Step {s}
              </span>
            ))}
          </div>
        )}

        <div className="mt-6">
          {done ? (
            <div className="p-4 bg-emerald-50 border border-emerald-200 rounded-md text-emerald-800">
              {form.successMessage}
            </div>
          ) : (
            <>
              <FormRenderer fields={fieldsForStep} values={values} onChange={setValues} />
              {err && <div className="mt-4 p-3 bg-red-50 border border-red-200 rounded-md text-sm text-red-700">{err}</div>}

              <div className="flex justify-between items-center mt-6">
                {form.multiStep && step > 1 ? (
                  <button onClick={() => setStep(step - 1)} className="text-sm border border-slate-300 hover:border-slate-400 rounded-md px-4 py-2">← Back</button>
                ) : <span />}
                {!isLast ? (
                  <button onClick={() => setStep(step + 1)} className="text-sm bg-brand-600 hover:bg-brand-700 text-white rounded-md px-4 py-2">Next →</button>
                ) : (
                  <button onClick={submit} disabled={submitting} className="text-sm bg-brand-600 hover:bg-brand-700 disabled:opacity-50 text-white rounded-md px-4 py-2">
                    {submitting ? "Submitting…" : "Submit"}
                  </button>
                )}
              </div>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
