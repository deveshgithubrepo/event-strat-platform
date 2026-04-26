import { api, unwrap } from "../common/api";
import type { ApiResponse } from "../common/types";
import type { FieldType, FormAnalytics, FormDef, FormFieldDef, PublicForm, Submission } from "./types";

interface PagedResponse<T> {
  items: T[];
  totalElements: number;
  totalPages: number;
  page: number;
  size: number;
  hasNext: boolean;
  hasPrevious: boolean;
}

export const formsApi = {
  list: async (): Promise<FormDef[]> => {
    const res = await api.get<ApiResponse<PagedResponse<FormDef>>>("/forms?size=100");
    return unwrap(res).items;
  },
  get: async (id: number): Promise<FormDef> =>
    unwrap(await api.get<ApiResponse<FormDef>>(`/forms/${id}`)),
  create: async (body: { name: string; slug: string; description?: string; multiStep?: boolean }) =>
    unwrap(await api.post<ApiResponse<FormDef>>("/forms", body)),
  update: async (id: number, body: Partial<FormDef>) =>
    unwrap(await api.put<ApiResponse<FormDef>>(`/forms/${id}`, body)),
  publish: async (id: number) =>
    unwrap(await api.post<ApiResponse<FormDef>>(`/forms/${id}/publish`, {})),
  unpublish: async (id: number) =>
    unwrap(await api.post<ApiResponse<FormDef>>(`/forms/${id}/unpublish`, {})),
  remove: async (id: number) => api.delete(`/forms/${id}`),
  analytics: async (id: number): Promise<FormAnalytics> =>
    unwrap(await api.get<ApiResponse<FormAnalytics>>(`/forms/${id}/analytics`)),
  submissions: async (id: number): Promise<Submission[]> => {
    const res = await api.get<ApiResponse<PagedResponse<Submission>>>(`/forms/${id}/submissions?size=100`);
    return unwrap(res).items;
  },
};

export const fieldsApi = {
  list: async (formId: number): Promise<FormFieldDef[]> =>
    unwrap(await api.get<ApiResponse<FormFieldDef[]>>(`/forms/${formId}/fields`)),
  create: async (formId: number, body: Omit<FormFieldDef, "id" | "formId" | "ord"> & { type: FieldType }) =>
    unwrap(await api.post<ApiResponse<FormFieldDef>>(`/forms/${formId}/fields`, body)),
  update: async (id: number, body: Partial<FormFieldDef>) =>
    unwrap(await api.put<ApiResponse<FormFieldDef>>(`/fields/${id}`, body)),
  reorder: async (formId: number, fieldIds: number[]) =>
    api.post(`/forms/${formId}/fields/reorder`, { fieldIds }),
  remove: async (id: number) => api.delete(`/fields/${id}`),
};

export const publicFormsApi = {
  get: async (slug: string): Promise<PublicForm> =>
    unwrap(await api.get<ApiResponse<PublicForm>>(`/public/forms/${slug}`)),
  submit: async (slug: string, data: Record<string, unknown>) =>
    unwrap(await api.post<ApiResponse<Submission>>(`/public/forms/${slug}/submit`, { data })),
};
