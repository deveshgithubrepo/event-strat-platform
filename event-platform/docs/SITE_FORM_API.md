# Site & Form Modules — API contracts

All authenticated endpoints expect `Authorization: Bearer <accessToken>`.
Responses are wrapped in `ApiResponse<T>`:

```json
{ "success": true, "data": { ... }, "timestamp": "2026-04-26T..." }
```

Errors:

```json
{ "success": false, "error": { "code": "BAD_REQUEST", "message": "..." } }
```

---

## Website Builder

### Sites

| Method | Path                          | Auth          | Description                  |
| ------ | ----------------------------- | ------------- | ---------------------------- |
| GET    | `/api/sites`                  | any           | List sites (paged)           |
| GET    | `/api/sites/{id}`             | any           | Get site by id               |
| POST   | `/api/sites`                  | ADMIN/ORG     | Create                       |
| PUT    | `/api/sites/{id}`             | ADMIN/ORG     | Update branding/metadata     |
| POST   | `/api/sites/{id}/publish`     | ADMIN/ORG     | Mark PUBLISHED + timestamp   |
| POST   | `/api/sites/{id}/unpublish`   | ADMIN/ORG     | Move back to DRAFT           |
| DELETE | `/api/sites/{id}`             | ADMIN         | Delete (cascades pages)      |

Create body:
```json
{ "name": "TechConf 2026", "slug": "techconf-2026", "subdomain": "techconf", "description": "..." }
```

Update body (all optional):
```json
{ "name": "...", "subdomain": "...", "description": "...",
  "primaryColor": "#2563eb", "secondaryColor": "#1e293b",
  "logoUrl": "...", "faviconUrl": "...", "theme": "default" }
```

### Pages

| Method | Path                                       | Auth         |
| ------ | ------------------------------------------ | ------------ |
| GET    | `/api/sites/{siteId}/pages`                | any          |
| POST   | `/api/sites/{siteId}/pages`                | ADMIN/ORG    |
| POST   | `/api/sites/{siteId}/pages/reorder`        | ADMIN/ORG    |
| GET    | `/api/pages/{id}`                          | any          |
| PUT    | `/api/pages/{id}`                          | ADMIN/ORG    |
| POST   | `/api/pages/{id}/publish`                  | ADMIN/ORG    |
| DELETE | `/api/pages/{id}`                          | ADMIN/ORG    |

Reorder body: `{ "pageIds": [12, 8, 15] }` — order must include every page in the site.

### Sections

| Method | Path                                         | Auth        |
| ------ | -------------------------------------------- | ----------- |
| GET    | `/api/pages/{pageId}/sections`               | any         |
| POST   | `/api/pages/{pageId}/sections`               | ADMIN/ORG   |
| POST   | `/api/pages/{pageId}/sections/reorder`       | ADMIN/ORG   |
| PUT    | `/api/sections/{id}`                         | ADMIN/ORG   |
| DELETE | `/api/sections/{id}`                         | ADMIN/ORG   |

Section body:
```json
{ "type": "HERO", "props": { "title": "...", "subtitle": "...", "ctaLabel": "...", "ctaUrl": "..." } }
```

Section types: `HERO`, `AGENDA`, `SPEAKERS`, `RICH_TEXT`, `CTA`, `GALLERY`, `FORM_EMBED`, `SPONSORS`, `FAQ`. The `props` shape is type-specific — see `frontend/src/modules/sites/types.ts` (`SECTION_DEFAULTS`).

### Media

| Method | Path                  | Auth         |
| ------ | --------------------- | ------------ |
| GET    | `/api/media`          | any          |
| POST   | `/api/media`          | ADMIN/ORG    |
| DELETE | `/api/media/{id}`     | ADMIN/ORG    |

Create body:
```json
{ "name": "hero.jpg", "url": "https://cdn.../hero.jpg", "mimeType": "image/jpeg", "sizeBytes": 234123, "altText": "Crowd at conference" }
```

> The platform currently stores asset URLs only (no inline binary upload). Pair it with any object store (S3, GCS, R2) and post the resulting URL.

### Public site render

| Method | Path                              | Auth   |
| ------ | --------------------------------- | ------ |
| GET    | `/api/public/sites/{slug}`        | none   |

Returns site + every PUBLISHED page + visible sections — ready to render publicly.

---

## Form Builder

### Forms

| Method | Path                              | Auth         |
| ------ | --------------------------------- | ------------ |
| GET    | `/api/forms`                      | any          |
| GET    | `/api/forms/{id}`                 | any          |
| POST   | `/api/forms`                      | ADMIN/ORG    |
| PUT    | `/api/forms/{id}`                 | ADMIN/ORG    |
| POST   | `/api/forms/{id}/publish`         | ADMIN/ORG    |
| POST   | `/api/forms/{id}/unpublish`       | ADMIN/ORG    |
| DELETE | `/api/forms/{id}`                 | ADMIN        |
| GET    | `/api/forms/{id}/analytics`       | ADMIN/ORG    |
| GET    | `/api/forms/{id}/submissions`     | ADMIN/ORG    |

Create body:
```json
{ "name": "Speaker Application", "slug": "speaker-application",
  "description": "...", "multiStep": false, "siteId": 1 }
```

### Fields

| Method | Path                                   | Auth        |
| ------ | -------------------------------------- | ----------- |
| GET    | `/api/forms/{formId}/fields`           | any         |
| POST   | `/api/forms/{formId}/fields`           | ADMIN/ORG   |
| POST   | `/api/forms/{formId}/fields/reorder`   | ADMIN/ORG   |
| PUT    | `/api/fields/{id}`                     | ADMIN/ORG   |
| DELETE | `/api/fields/{id}`                     | ADMIN/ORG   |

Field types: `TEXT`, `TEXTAREA`, `EMAIL`, `NUMBER`, `PHONE`, `URL`, `DATE`, `SELECT`, `RADIO`, `CHECKBOX`, `MULTI_CHECKBOX`, `FILE`, `HEADING`, `PARAGRAPH`.

Create body:
```json
{ "type": "SELECT",
  "fieldKey": "track",
  "label": "Preferred track",
  "required": true,
  "step": 1,
  "options": [
    { "label": "Backend", "value": "backend" },
    { "label": "Frontend", "value": "frontend" }
  ],
  "validation": {},
  "conditional": { "field": "isExperienced", "equals": "true" }
}
```

**Validation rules** (server-enforced — see `FormValidator.java`):
- Text/Textarea: `minLength`, `maxLength`, `pattern`
- Number: `min`, `max`
- Email/URL/Phone: format
- Select/Radio/Multi-checkbox: value must be in `options`

**Conditional logic**: a field is hidden (and skipped on validation) when `data[conditional.field] != conditional.equals`.

### Public form render & submit

| Method | Path                                    | Auth         |
| ------ | --------------------------------------- | ------------ |
| GET    | `/api/public/forms/{slug}`              | none         |
| POST   | `/api/public/forms/{slug}/submit`       | none/any     |

Submit body:
```json
{ "data": { "fullName": "Ada Lovelace", "email": "a@l.dev", "track": "backend",
            "abstract": "...", "consent": true } }
```

The validator runs server-side against the form's field schema. Submissions are stored in `form_submissions` (JSONB) and an audit entry is written.

### Analytics

```json
{ "formId": 1, "formSlug": "speaker-application",
  "totalSubmissions": 42, "submissionsLast24h": 3, "submissionsLast7d": 18 }
```

---

## Sample data (seeded by V2 migration)

- **Site:** `techconf-2026` (PUBLISHED) — visit `GET /api/public/sites/techconf-2026`
  - 1 home page with HERO, AGENDA, SPEAKERS, CTA sections
- **Form:** `speaker-application` (PUBLISHED) — visit `GET /api/public/forms/speaker-application`
  - 5 fields: fullName (TEXT), email (EMAIL), track (SELECT), abstract (TEXTAREA), consent (CHECKBOX)

UI routes in the frontend:
- `http://localhost:5173/sites` — admin site list
- `http://localhost:5173/preview/techconf-2026` — public-style render of the seeded site
- `http://localhost:5173/forms` — admin form list
- `http://localhost:5173/forms/public/speaker-application` — public-style submission UI
