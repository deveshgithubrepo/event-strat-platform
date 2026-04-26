# Exhibitor + Conference Modules — API contracts

All authenticated routes require `Authorization: Bearer <accessToken>`.
Standard `ApiResponse<T>` wrapper applies to every endpoint.

---

## Exhibitor Portal

### Profile

| Method | Path                          | Auth         | Notes                                  |
| ------ | ----------------------------- | ------------ | -------------------------------------- |
| GET    | `/api/exhibitors/me`          | any          | Auto-creates an exhibitor profile      |
| PUT    | `/api/exhibitors/me`          | any          | Update own profile (status is locked)  |
| GET    | `/api/exhibitors`             | ADMIN/ORG    | List (paged)                           |
| GET    | `/api/exhibitors/{id}`        | ADMIN/ORG    |                                        |
| PUT    | `/api/exhibitors/{id}`        | ADMIN/ORG    | Includes status change (approve etc.)  |

### Booths & bookings

| Method | Path                                       | Auth         |
| ------ | ------------------------------------------ | ------------ |
| GET    | `/api/booths?organizationId=...`           | any          |
| GET    | `/api/booths/available`                    | any          |
| POST   | `/api/booths`                              | ADMIN/ORG    |
| POST   | `/api/booths/book`                         | any          |
| GET    | `/api/exhibitors/{exhibitorId}/bookings`   | any          |
| POST   | `/api/bookings/{id}/cancel`                | any          |

`POST /api/booths/book` body: `{ "boothId": 12, "notes": "Need power" }`. Booth flips to `RESERVED`. A unique partial index in Postgres prevents two active bookings for the same booth.

### Mock payments

| Method | Path                                | Auth         |
| ------ | ----------------------------------- | ------------ |
| POST   | `/api/payments/intent`              | any          |
| POST   | `/api/payments/{id}/capture`        | any          |
| POST   | `/api/payments/{id}/fail`           | ADMIN/ORG    |
| GET    | `/api/payments/booking/{bookingId}` | any          |

`intent` body: `{ "bookingId": 5 }`. The mock provider issues a `mock_<uuid>` reference. `capture` flips both the payment to `CAPTURED` and the linked booking to `PAID` (and the booth to `PAID`) in one transaction. In production replace `PaymentService` with a real PSP integration (Stripe Payment Intents, etc.) — the contract is unchanged.

### Documents

| Method | Path                                            | Auth         |
| ------ | ----------------------------------------------- | ------------ |
| GET    | `/api/exhibitors/{exhibitorId}/documents`       | any          |
| POST   | `/api/exhibitors/{exhibitorId}/documents`       | any          |
| POST   | `/api/documents/{id}/review`                    | ADMIN/ORG    |
| DELETE | `/api/documents/{id}`                           | any          |

Upload body (URL-only — pair with S3/GCS):
```json
{ "name": "Insurance certificate", "url": "https://cdn.../insurance.pdf", "docType": "INSURANCE" }
```

Review body:
```json
{ "status": "APPROVED", "notes": "Verified — coverage looks good." }
```

### Passes (QR)

| Method | Path                                          | Auth                |
| ------ | --------------------------------------------- | ------------------- |
| GET    | `/api/exhibitors/{exhibitorId}/passes`        | any                 |
| POST   | `/api/exhibitors/{exhibitorId}/passes`        | any                 |
| POST   | `/api/passes/{id}/revoke`                     | ADMIN/ORG           |
| GET    | `/api/passes/verify/{token}`                  | ADMIN/ORG/STAFF     |

Issue body:
```json
{ "holderName": "Ada Lovelace", "holderEmail": "ada@acme.com",
  "role": "OWNER", "validFrom": "2026-09-01", "validTo": "2026-09-04" }
```

The response includes a `qrToken` (16-char unique) and a `qrImageUrl` that points at a public QR rendering endpoint — the dashboard simply embeds the image. On-site staff scan the QR and call `GET /api/passes/verify/{token}` to confirm validity.

---

## Conference Management

### Tracks

| Method | Path                  | Auth          |
| ------ | --------------------- | ------------- |
| GET    | `/api/tracks`         | any           |
| POST   | `/api/tracks`         | ADMIN/ORG     |
| PUT    | `/api/tracks/{id}`    | ADMIN/ORG     |
| DELETE | `/api/tracks/{id}`    | ADMIN/ORG     |

Body: `{ "name": "Backend", "slug": "backend", "description": "...", "color": "#2563eb" }`.

### Speakers

| Method | Path                    | Auth         |
| ------ | ----------------------- | ------------ |
| GET    | `/api/speakers`         | any          |
| GET    | `/api/speakers/{id}`    | any          |
| POST   | `/api/speakers`         | ADMIN/ORG    |
| PUT    | `/api/speakers/{id}`    | ADMIN/ORG    |
| DELETE | `/api/speakers/{id}`    | ADMIN/ORG    |

### Abstract submission + review workflow

| Method | Path                                  | Auth         |
| ------ | ------------------------------------- | ------------ |
| GET    | `/api/abstracts?status=SUBMITTED`     | any          |
| GET    | `/api/abstracts/{id}`                 | any          |
| POST   | `/api/abstracts`                      | any          |
| PUT    | `/api/abstracts/{id}`                 | any          |
| POST   | `/api/abstracts/{id}/decision`        | ADMIN/ORG    |
| GET    | `/api/abstracts/{abstractId}/reviews` | ADMIN/ORG    |
| POST   | `/api/abstracts/{abstractId}/reviews` | ADMIN/ORG    |
| GET    | `/api/reviews/me`                     | ADMIN/ORG    |
| DELETE | `/api/reviews/{id}`                   | ADMIN/ORG    |

**Workflow:**
1. Author POSTs `/api/abstracts` → status `SUBMITTED`.
2. Reviewer POSTs `/api/abstracts/{id}/reviews` (one row per (abstract, reviewer) — upsert).
   - First review automatically moves the abstract to `UNDER_REVIEW`.
3. Organizer POSTs `/api/abstracts/{id}/decision` with `ACCEPTED`/`REJECTED`.

Review body:
```json
{ "score": 4, "recommendation": "WEAK_ACCEPT", "comments": "Strong topic, examples could go deeper." }
```

Recommendations: `ACCEPT`, `WEAK_ACCEPT`, `BORDERLINE`, `WEAK_REJECT`, `REJECT`.

### Sessions

| Method | Path                          | Auth          |
| ------ | ----------------------------- | ------------- |
| GET    | `/api/sessions`               | any           |
| GET    | `/api/sessions/schedule`      | any           |
| GET    | `/api/sessions/{id}`          | any           |
| POST   | `/api/sessions`               | ADMIN/ORG     |
| PUT    | `/api/sessions/{id}`          | ADMIN/ORG     |
| DELETE | `/api/sessions/{id}`          | ADMIN/ORG     |

Create body:
```json
{ "title": "Building scalable systems",
  "description": "...",
  "startsAt": "2026-09-02T14:00:00Z",
  "endsAt":   "2026-09-02T15:00:00Z",
  "room": "Hall A",
  "capacity": 200,
  "trackId": 1,
  "abstractId": 5,
  "speakerIds": [2, 7] }
```

A DB-level `CHECK (ends_at > starts_at)` and the same check in the service guard against zero-length sessions.

---

## Sample data (seeded by V3 migration)

- 4 tracks: Backend, Frontend, AI/ML, Product
- 6 booths in Halls A & B (`A-01`…`B-03`) at $1,500 / $2,800 / $5,000 USD
- 2 featured speakers: Ada Lovelace, Grace Hopper

UI routes:
- `http://localhost:5173/exhibitor` — Exhibitor portal (auto-creates a profile for the signed-in user)
- `http://localhost:5173/conference` — Conference admin (Tracks · Abstracts · Speakers · Sessions)

## End-to-end exhibitor flow (curl)

```bash
TOKEN=...   # from /api/auth/login

# 1. Fetch / create exhibitor profile
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/exhibitors/me

# 2. List available booths
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/booths/available

# 3. Reserve booth #1
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"boothId":1}' http://localhost:8080/api/booths/book

# 4. Create payment intent for booking
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"bookingId":1}' http://localhost:8080/api/payments/intent

# 5. Capture (mock)
curl -s -X POST -H "Authorization: Bearer $TOKEN" \
  http://localhost:8080/api/payments/1/capture

# 6. Issue a QR pass
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"holderName":"Ada","role":"OWNER"}' \
  http://localhost:8080/api/exhibitors/1/passes
```

## End-to-end conference flow (curl)

```bash
# Submit an abstract
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"title":"Distributed consensus, briefly","summary":"Paxos/Raft in 30 minutes","body":"Full body here","trackId":1}' \
  http://localhost:8080/api/abstracts

# Review it
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"score":4,"recommendation":"ACCEPT","comments":"Strong topic"}' \
  http://localhost:8080/api/abstracts/1/reviews

# Decide
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"status":"ACCEPTED","decisionNotes":"Welcome aboard"}' \
  http://localhost:8080/api/abstracts/1/decision

# Schedule a session
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"title":"Distributed consensus","startsAt":"2026-09-02T14:00:00Z","endsAt":"2026-09-02T14:45:00Z","trackId":1,"abstractId":1,"speakerIds":[1,2],"room":"Hall A","capacity":200}' \
  http://localhost:8080/api/sessions
```
