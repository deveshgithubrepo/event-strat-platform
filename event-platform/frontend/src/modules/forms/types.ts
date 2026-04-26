export type FormStatus = "DRAFT" | "PUBLISHED" | "ARCHIVED";

export type FieldType =
  | "TEXT" | "TEXTAREA" | "EMAIL" | "NUMBER" | "PHONE" | "URL" | "DATE"
  | "SELECT" | "RADIO" | "CHECKBOX" | "MULTI_CHECKBOX" | "FILE"
  | "HEADING" | "PARAGRAPH";

export interface FormDef {
  id: number;
  organizationId: number;
  siteId?: number | null;
  name: string;
  slug: string;
  description?: string | null;
  multiStep: boolean;
  status: FormStatus;
  successMessage?: string;
  createdAt: string;
}

export interface FieldOption { label: string; value: string; }

export interface FormFieldDef {
  id: number;
  formId: number;
  step: number;
  ord: number;
  type: FieldType;
  fieldKey: string;
  label: string;
  placeholder?: string | null;
  helpText?: string | null;
  required: boolean;
  options: FieldOption[];
  validation: Record<string, unknown>;
  conditional?: { field: string; equals: string } | null;
}

export interface PublicForm {
  name: string;
  slug: string;
  description?: string;
  multiStep: boolean;
  successMessage: string;
  fields: PublicField[];
}

export interface PublicField {
  step: number;
  ord: number;
  type: FieldType;
  fieldKey: string;
  label: string;
  placeholder?: string;
  helpText?: string;
  required: boolean;
  options: FieldOption[];
  validation: Record<string, unknown>;
  conditional?: { field: string; equals: string } | null;
}

export interface Submission {
  id: number;
  formId: number;
  submitterUserId?: number | null;
  data: Record<string, unknown>;
  ipAddress?: string;
  submittedAt: string;
}

export interface FormAnalytics {
  formId: number;
  formSlug: string;
  totalSubmissions: number;
  submissionsLast24h: number;
  submissionsLast7d: number;
}

export const FIELD_TYPES: FieldType[] = [
  "TEXT", "TEXTAREA", "EMAIL", "NUMBER", "PHONE", "URL", "DATE",
  "SELECT", "RADIO", "CHECKBOX", "MULTI_CHECKBOX", "FILE", "HEADING", "PARAGRAPH",
];

export const FIELD_TYPES_WITH_OPTIONS: FieldType[] = ["SELECT", "RADIO", "MULTI_CHECKBOX"];
