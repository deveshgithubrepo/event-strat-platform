# Attendee App — API contracts

All authenticated routes require `Authorization: Bearer <accessToken>`.
Standard `ApiResponse<T>` wrapper applies.

---

## OTP Authentication (passwordless)

| Method | Path                       | Auth   | Notes                                |
| ------ | -------------------------- | ------ | ------------------------------------ |
| POST   | `/api/auth/otp/request`    | none   | Email a 6-digit code (10-min TTL)    |
| POST   | `/api/auth/otp/verify`     | none   | Returns access + refresh tokens      |

Request body: `{ "email": "ada@example.com" }`. Response is intentionally generic ("If the email is valid, a code has been sent.") so we don't leak which addresses exist.

Verify body: `{ "email": "...", "code": "123456" }`. On first verify for a new email, the platform auto-creates a User with the `ATTENDEE` role (and a random unguessable password — they only ever sign in via OTP). On subsequent logins it reuses the same user.

> The mock provider logs the code into the `notifications` table — in dev you can read it back from `GET /api/notifications` (admin) or grep the backend logs for `[mock-notify]`.

Limits: max 5 verify attempts per code; codes expire after 10 minutes. Each new code request generates a fresh one — earlier codes remain valid until they expire/exceed attempt limit.

---

## Attendee profile + directory

| Method | Path                       | Auth   |
| ------ | -------------------------- | ------ |
| GET    | `/api/attendee/me`         | any    | Auto-creates profile on first hit  |
| PUT    | `/api/attendee/me`         | any    |                                    |
| GET    | `/api/attendee/directory?q=…` | any | Search across name, email, headline, company |

Profile body:
```json
{ "headline": "Senior Engineer at Acme",
  "company": "Acme", "roleTitle": "Senior Engineer",
  "location": "Berlin",
  "interests": ["kubernetes", "observability"],
  "lookingFor": ["hiring", "co-founders"],
  "allowNetworking": true }
```

The profile carries a unique `badgeToken` (16 chars, prefixed `BADGE-`) and a `badgeImageUrl` ready to embed (renders the QR via `api.qrserver.com`). The token is generated on profile creation and is not regenerable from the API — protect it.

Directory results omit the caller and respect `allowNetworking=false`.

---

## Agenda — personal session bookmarks

| Method | Path                                          | Auth |
| ------ | --------------------------------------------- | ---- |
| GET    | `/api/attendee/agenda`                        | any  |
| POST   | `/api/attendee/agenda/{sessionId}`            | any  |
| DELETE | `/api/attendee/agenda/{sessionId}`            | any  |
| POST   | `/api/attendee/agenda/{sessionId}/attended?attended=true` | any |

Each agenda entry returns the full `SessionView` (with track, speakers, room, capacity), so the frontend can render a personalized schedule without an extra round-trip per session.

To list every available session for filtering, use the existing `GET /api/sessions/schedule` endpoint from the conference module.

---

## Networking — connection requests

| Method | Path                                              | Auth |
| ------ | ------------------------------------------------- | ---- |
| GET    | `/api/attendee/networking/requests`               | any  |
| POST   | `/api/attendee/networking/requests`               | any  |
| POST   | `/api/attendee/networking/requests/{id}/accept`   | any (recipient) |
| POST   | `/api/attendee/networking/requests/{id}/decline`  | any (recipient) |
| POST   | `/api/attendee/networking/requests/{id}/cancel`   | any (sender)    |

Send body: `{ "recipientUserId": 7, "message": "Loved your talk!", "proposedAt": "2026-09-02T15:00:00Z", "location": "Booth A-01" }`.

States: `PENDING` → `ACCEPTED` / `DECLINED` / `CANCELLED`. A user cannot send a duplicate while another request is pending between the same pair. Both sending and responding write an `IN_APP` notification visible in `/api/notifications`.

---

## Chat — 1:1 messaging

| Method | Path                                  | Auth |
| ------ | ------------------------------------- | ---- |
| GET    | `/api/attendee/chat/inbox`            | any  | List of threads with last message + unread |
| GET    | `/api/attendee/chat/threads/{peerId}` | any  | Full message history; auto-marks inbound as read |
| POST   | `/api/attendee/chat/send`             | any  |                                         |
| GET    | `/api/attendee/chat/poll?since=<iso>` | any  | Returns messages received after the cursor |

Send body: `{ "recipientUserId": 7, "body": "Hey!" }`.

Poll response:
```json
{ "messages": [...], "unread": 2, "now": "2026-04-26T10:00:00Z" }
```

Use `now` as the next call's `since` cursor — the frontend simply does this on a 3-second `setInterval` (no WebSocket required). The endpoint is cheap: a single index lookup on `(recipient_id, sent_at)`.

> If you need true real-time later, the contract is unchanged — drop in a WebSocket session that pushes the same `ChatMessageView` payload. The frontend will automatically also receive via polling so there's no race.

---

## Digital badge & QR access

Each attendee profile has a `badgeToken` like `BADGE-12AB34CD5678EF90`. The existing **Access Scanner** (`POST /api/access/scan`) now recognizes it: if the scanned token doesn't match an `ExhibitorPass`, it falls back to `AttendeeProfile.badgeToken`. Match → `granted: true, reason: "OK"` and the access log row records the attendee's name and `holderRole = "ATTENDEE"`.

This means the same gate scanner UI handles attendees, exhibitor staff, and any future pass type unified.

---

## End-to-end attendee flow (curl)

```bash
# 1. Request a code
curl -s -X POST http://localhost:8080/api/auth/otp/request \
  -H "Content-Type: application/json" -d '{"email":"ada@example.com"}'

# 2. Find the code in the dev outbox (admin login required)
ADMIN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@event.local","password":"Admin@1234"}' \
  | python3 -c 'import sys,json; print(json.load(sys.stdin)["data"]["accessToken"])')
curl -s -H "Authorization: Bearer $ADMIN" "http://localhost:8080/api/notifications?size=1" \
  | python3 -m json.tool       # the most recent OTP email is at the top

# 3. Verify (replace 123456 with the real code)
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/otp/verify \
  -H "Content-Type: application/json" \
  -d '{"email":"ada@example.com","code":"123456"}' \
  | python3 -c 'import sys,json; print(json.load(sys.stdin)["data"]["accessToken"])')

# 4. Build my profile
curl -s -X PUT -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"headline":"Distributed systems engineer","company":"Acme","interests":["kubernetes","postgres"]}' \
  http://localhost:8080/api/attendee/me

# 5. Bookmark a session
curl -s -X POST -H "Authorization: Bearer $TOKEN" \
  http://localhost:8080/api/attendee/agenda/1

# 6. Search the directory
curl -s -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/api/attendee/directory?q=admin"

# 7. Send a connection request
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"recipientUserId":4,"message":"Loved your talk yesterday!"}' \
  http://localhost:8080/api/attendee/networking/requests

# 8. Send a chat message
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"recipientUserId":4,"body":"Hi!"}' \
  http://localhost:8080/api/attendee/chat/send

# 9. Poll for new messages
curl -s -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/api/attendee/chat/poll" | python3 -m json.tool
```

---

## UI

- `http://localhost:5173/otp` — OTP login screen
- `http://localhost:5173/app` — attendee home (5-tab bottom nav: Home · Agenda · Network · Chat · Badge)
- `http://localhost:5173/app/profile` — edit profile (also reachable via the ☰ menu)
- `http://localhost:5173/app/notifications` — in-app notifications

The attendee app uses a **separate, mobile-first shell** (max-width 384px, fixed-bottom tab bar, top header with hamburger menu). The admin shell remains untouched.
