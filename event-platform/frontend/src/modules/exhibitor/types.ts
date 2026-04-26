export type ExhibitorStatus = "PENDING" | "APPROVED" | "REJECTED" | "SUSPENDED";
export type BoothStatus = "AVAILABLE" | "RESERVED" | "PAID" | "BLOCKED";
export type BookingStatus = "RESERVED" | "PAID" | "CANCELLED";
export type PaymentStatus = "INITIATED" | "CAPTURED" | "FAILED" | "REFUNDED";
export type DocumentStatus = "PENDING" | "APPROVED" | "REJECTED";

export interface Exhibitor {
  id: number;
  organizationId: number;
  userId?: number | null;
  companyName: string;
  contactEmail: string;
  contactPhone?: string | null;
  website?: string | null;
  logoUrl?: string | null;
  description?: string | null;
  status: ExhibitorStatus;
}

export interface Booth {
  id: number;
  code: string;
  zone?: string | null;
  sizeSqm?: number | null;
  priceCents: number;
  currency: string;
  status: BoothStatus;
}

export interface Booking {
  id: number;
  boothId: number;
  boothCode: string;
  exhibitorId: number;
  companyName: string;
  status: BookingStatus;
  notes?: string | null;
  priceCents: number;
  currency: string;
  createdAt: string;
}

export interface Payment {
  id: number;
  bookingId: number;
  amountCents: number;
  currency: string;
  status: PaymentStatus;
  provider: string;
  providerRef?: string;
  capturedAt?: string;
  createdAt: string;
}

export interface ExhDocument {
  id: number;
  exhibitorId: number;
  name: string;
  url: string;
  docType?: string;
  status: DocumentStatus;
  notes?: string;
  uploadedAt: string;
}

export interface ExhPass {
  id: number;
  exhibitorId: number;
  holderName: string;
  holderEmail?: string;
  role: string;
  qrToken: string;
  qrImageUrl: string;
  validFrom?: string;
  validTo?: string;
  revoked: boolean;
}

export function formatPrice(cents: number, currency: string): string {
  const value = cents / 100;
  try {
    return new Intl.NumberFormat(undefined, { style: "currency", currency }).format(value);
  } catch {
    return `${currency} ${value.toFixed(2)}`;
  }
}
