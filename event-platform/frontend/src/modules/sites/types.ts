export type SiteStatus = "DRAFT" | "PUBLISHED" | "ARCHIVED";

export type SectionType =
  | "HERO" | "AGENDA" | "SPEAKERS" | "RICH_TEXT" | "CTA"
  | "GALLERY" | "FORM_EMBED" | "SPONSORS" | "FAQ";

export interface Site {
  id: number;
  organizationId: number;
  name: string;
  slug: string;
  subdomain?: string | null;
  description?: string | null;
  primaryColor?: string;
  secondaryColor?: string;
  logoUrl?: string | null;
  faviconUrl?: string | null;
  theme: string;
  status: SiteStatus;
  publishedAt?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface Page {
  id: number;
  siteId: number;
  title: string;
  slug: string;
  ord: number;
  home: boolean;
  status: SiteStatus;
  seoTitle?: string | null;
  seoDescription?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface Section {
  id: number;
  pageId: number;
  type: SectionType;
  ord: number;
  props: Record<string, unknown>;
  visible: boolean;
}

export interface PublicSection {
  type: SectionType;
  props: Record<string, unknown>;
}

export interface PublicPage {
  title: string;
  slug: string;
  home: boolean;
  seoTitle?: string;
  seoDescription?: string;
  sections: PublicSection[];
}

export interface PublicSite {
  name: string;
  slug: string;
  subdomain?: string;
  description?: string;
  primaryColor?: string;
  secondaryColor?: string;
  logoUrl?: string;
  faviconUrl?: string;
  theme: string;
  pages: PublicPage[];
}

export const SECTION_TYPES: SectionType[] = [
  "HERO", "AGENDA", "SPEAKERS", "RICH_TEXT", "CTA", "GALLERY", "FORM_EMBED", "SPONSORS", "FAQ",
];

export const SECTION_DEFAULTS: Record<SectionType, Record<string, unknown>> = {
  HERO: { title: "Headline", subtitle: "Subheadline", ctaLabel: "Learn more", ctaUrl: "#", backgroundUrl: "" },
  AGENDA: { title: "Agenda", items: [{ time: "09:00", title: "Opening", speaker: "" }] },
  SPEAKERS: { title: "Speakers", items: [{ name: "Speaker name", role: "Title", photo: "" }] },
  RICH_TEXT: { title: "About", body: "Tell your story here." },
  CTA: { title: "Call to action", subtitle: "", ctaLabel: "Sign up", ctaUrl: "#" },
  GALLERY: { title: "Gallery", images: [] },
  FORM_EMBED: { formSlug: "" },
  SPONSORS: { title: "Sponsors", items: [] },
  FAQ: { title: "FAQ", items: [{ q: "Question?", a: "Answer." }] },
};
