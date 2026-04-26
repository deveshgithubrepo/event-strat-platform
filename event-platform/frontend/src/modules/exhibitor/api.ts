import { api, unwrap } from "../common/api";
import type { ApiResponse } from "../common/types";
import type { Booking, Booth, ExhDocument, ExhPass, Exhibitor, Payment } from "./types";

interface PagedResponse<T> {
  items: T[]; totalElements: number; totalPages: number; page: number; size: number;
  hasNext: boolean; hasPrevious: boolean;
}

export const exhibitorApi = {
  me: async (): Promise<Exhibitor> =>
    unwrap(await api.get<ApiResponse<Exhibitor>>("/exhibitors/me")),
  updateMe: async (body: Partial<Exhibitor>): Promise<Exhibitor> =>
    unwrap(await api.put<ApiResponse<Exhibitor>>("/exhibitors/me", body)),
  list: async (): Promise<Exhibitor[]> => {
    const res = await api.get<ApiResponse<PagedResponse<Exhibitor>>>("/exhibitors?size=100");
    return unwrap(res).items;
  },
};

export const boothApi = {
  available: async (): Promise<Booth[]> =>
    unwrap(await api.get<ApiResponse<Booth[]>>("/booths/available")),
  list: async (): Promise<Booth[]> => {
    const res = await api.get<ApiResponse<PagedResponse<Booth>>>("/booths?size=100");
    return unwrap(res).items;
  },
  create: async (body: { code: string; zone?: string; sizeSqm?: number; priceCents: number; currency?: string }) =>
    unwrap(await api.post<ApiResponse<Booth>>("/booths", body)),
  book: async (boothId: number, notes?: string): Promise<Booking> =>
    unwrap(await api.post<ApiResponse<Booking>>("/booths/book", { boothId, notes })),
  bookingsForExhibitor: async (exhibitorId: number): Promise<Booking[]> =>
    unwrap(await api.get<ApiResponse<Booking[]>>(`/exhibitors/${exhibitorId}/bookings`)),
  cancelBooking: async (id: number) =>
    api.post(`/bookings/${id}/cancel`),
};

export const paymentApi = {
  intent: async (bookingId: number): Promise<Payment> =>
    unwrap(await api.post<ApiResponse<Payment>>("/payments/intent", { bookingId })),
  capture: async (id: number): Promise<Payment> =>
    unwrap(await api.post<ApiResponse<Payment>>(`/payments/${id}/capture`, {})),
  fail: async (id: number): Promise<Payment> =>
    unwrap(await api.post<ApiResponse<Payment>>(`/payments/${id}/fail`, {})),
  forBooking: async (bookingId: number): Promise<Payment[]> =>
    unwrap(await api.get<ApiResponse<Payment[]>>(`/payments/booking/${bookingId}`)),
};

export const exhDocumentApi = {
  list: async (exhibitorId: number): Promise<ExhDocument[]> =>
    unwrap(await api.get<ApiResponse<ExhDocument[]>>(`/exhibitors/${exhibitorId}/documents`)),
  upload: async (exhibitorId: number, body: { name: string; url: string; docType?: string }) =>
    unwrap(await api.post<ApiResponse<ExhDocument>>(`/exhibitors/${exhibitorId}/documents`, body)),
  review: async (id: number, body: { status: "APPROVED" | "REJECTED" | "PENDING"; notes?: string }) =>
    unwrap(await api.post<ApiResponse<ExhDocument>>(`/documents/${id}/review`, body)),
  remove: async (id: number) => api.delete(`/documents/${id}`),
};

export const passApi = {
  list: async (exhibitorId: number): Promise<ExhPass[]> =>
    unwrap(await api.get<ApiResponse<ExhPass[]>>(`/exhibitors/${exhibitorId}/passes`)),
  issue: async (exhibitorId: number, body: { holderName: string; holderEmail?: string; role?: string; validFrom?: string; validTo?: string }) =>
    unwrap(await api.post<ApiResponse<ExhPass>>(`/exhibitors/${exhibitorId}/passes`, body)),
  revoke: async (id: number) =>
    unwrap(await api.post<ApiResponse<ExhPass>>(`/passes/${id}/revoke`, {})),
  verify: async (token: string): Promise<ExhPass> =>
    unwrap(await api.get<ApiResponse<ExhPass>>(`/passes/verify/${token}`)),
};
