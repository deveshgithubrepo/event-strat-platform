import { api, unwrap } from "../common/api";
import type { ApiResponse } from "../common/types";
import type { Page, PublicSite, Section, SectionType, Site } from "./types";

interface PagedResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
  hasPrevious: boolean;
}

export const sitesApi = {
  list: async (): Promise<Site[]> => {
    const res = await api.get<ApiResponse<PagedResponse<Site>>>("/sites?size=100");
    return unwrap(res).items;
  },
  get: async (id: number): Promise<Site> =>
    unwrap(await api.get<ApiResponse<Site>>(`/sites/${id}`)),
  create: async (body: { name: string; slug: string; subdomain?: string; description?: string }) =>
    unwrap(await api.post<ApiResponse<Site>>("/sites", body)),
  update: async (id: number, body: Partial<Site>) =>
    unwrap(await api.put<ApiResponse<Site>>(`/sites/${id}`, body)),
  publish: async (id: number) =>
    unwrap(await api.post<ApiResponse<Site>>(`/sites/${id}/publish`, {})),
  unpublish: async (id: number) =>
    unwrap(await api.post<ApiResponse<Site>>(`/sites/${id}/unpublish`, {})),
  remove: async (id: number) =>
    api.delete(`/sites/${id}`),
};

export const pagesApi = {
  list: async (siteId: number): Promise<Page[]> =>
    unwrap(await api.get<ApiResponse<Page[]>>(`/sites/${siteId}/pages`)),
  get: async (id: number): Promise<Page> =>
    unwrap(await api.get<ApiResponse<Page>>(`/pages/${id}`)),
  create: async (siteId: number, body: { title: string; slug: string; home?: boolean }) =>
    unwrap(await api.post<ApiResponse<Page>>(`/sites/${siteId}/pages`, body)),
  update: async (id: number, body: Partial<Page>) =>
    unwrap(await api.put<ApiResponse<Page>>(`/pages/${id}`, body)),
  publish: async (id: number) =>
    unwrap(await api.post<ApiResponse<Page>>(`/pages/${id}/publish`, {})),
  reorder: async (siteId: number, pageIds: number[]) =>
    api.post(`/sites/${siteId}/pages/reorder`, { pageIds }),
  remove: async (id: number) =>
    api.delete(`/pages/${id}`),
};

export const sectionsApi = {
  list: async (pageId: number): Promise<Section[]> =>
    unwrap(await api.get<ApiResponse<Section[]>>(`/pages/${pageId}/sections`)),
  create: async (pageId: number, body: { type: SectionType; props: Record<string, unknown> }) =>
    unwrap(await api.post<ApiResponse<Section>>(`/pages/${pageId}/sections`, body)),
  update: async (id: number, body: Partial<Section>) =>
    unwrap(await api.put<ApiResponse<Section>>(`/sections/${id}`, body)),
  reorder: async (pageId: number, sectionIds: number[]) =>
    api.post(`/pages/${pageId}/sections/reorder`, { sectionIds }),
  remove: async (id: number) =>
    api.delete(`/sections/${id}`),
};

export const publicSitesApi = {
  get: async (slug: string): Promise<PublicSite> =>
    unwrap(await api.get<ApiResponse<PublicSite>>(`/public/sites/${slug}`)),
};
