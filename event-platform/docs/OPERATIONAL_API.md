# Operational Modules — API contracts

Authentication: `Authorization: Bearer <accessToken>` on every endpoint below.
All responses are wrapped in `ApiResponse<T>`.

---

## Campaign Management

| Method | Path                                   | Auth         | Notes                          |
| ------ | -------------------------------------- | ------------ | ------------------------------ |
| GET    | `/api/campaigns`                       | ADMIN/ORG    | List (paged)                   |
| GET    | `/api/campaigns/{id}`                  | ADMIN/ORG    |                                |
| POST   | `/api/campaigns`                       | ADMIN/ORG    |                                |
| PUT    | `/api/campaigns/{id}`                  | ADMIN/ORG    | Cannot edit if SENT            |
| DELETE | `/api/campaigns/{id}`                  | ADMIN/ORG    |                                |
| POST   | `/api/campaigns/{id}/send`             | ADMIN/ORG    | Resolves audience, fans out    |

Create body:
```json
{ "name": "Welcome", "channel": "EMAIL", "audience": "ALL",
  "subject": "Welcome to TechConf",
  "body": "Hi {{firstName}}, …",
  "scheduledAt": "2026-09-01T10:00:00Z" }
```

**Audience selectors**: `ALL`, `ATTENDEES`, `EXHIBITORS`, `SPEAKERS`, `VIPS`, `STAFF`, `CUSTOM`. The campaign service resolves the recipient list based on user roles and organization at send-time.

**Body templating tokens**: `{{firstName}}`, `{{lastName}}`, `{{email}}`, `{{name}}`. Each recipient gets a personalized render.

Send response:
```json
{ "sent": 47, "failed": 0, "skipped": 3 }
```

> Sending fans out via the central `NotificationService`, which writes one row per recipient into `notifications` (the **mock outbox**). Swap `NotificationService.dispatch()` for a real provider (SendGrid / Twilio / SNS) — the API surface stays the same.

### Notification log (cross-cutting)

| Method | Path                  | Auth         |
| ------ | --------------------- | ------------ |
| GET    | `/api/notifications`  | ADMIN/ORG    |

Lists every email/SMS the platform has dispatched, keyed by `relatedType` + `relatedId` (Campaign, Seat, TravelRequest, StaffTask, etc.) so you can audit any flow.

---

## VIP Seating & Zone Management

### Zones

| Method | Path                  | Auth         |
| ------ | --------------------- | ------------ |
| GET    | `/api/zones`          | any          |
| POST   | `/api/zones`          | ADMIN/ORG    |
| PUT    | `/api/zones/{id}`     | ADMIN/ORG    |
| DELETE | `/api/zones/{id}`     | ADMIN/ORG    |

Zone types: `GENERAL`, `VIP`, `PRESS`, `STAFF`, `EXHIBITOR`, `RESTRICTED`. Each zone view returns live `assignedSeats` / `availableSeats` counts.

### Seats

| Method | Path                                  | Auth                |
| ------ | ------------------------------------- | ------------------- |
| GET    | `/api/zones/{zoneId}/seats`           | any                 |
| POST   | `/api/zones/{zoneId}/seats`           | ADMIN/ORG           |
| POST   | `/api/seats/{id}/assign`              | ADMIN/ORG           |
| POST   | `/api/seats/{id}/unassign`            | ADMIN/ORG           |
| POST   | `/api/seats/{id}/check-in`            | ADMIN/ORG/STAFF     |
| POST   | `/api/seats/{id}/block?block=true`    | ADMIN/ORG           |

Assign body: `{ "userId": 42, "notes": "Front row, please" }`. Assignment automatically emails the user via `NotificationService`.

Seat statuses: `AVAILABLE` → `ASSIGNED` → `CHECKED_IN`. `BLOCKED` puts a seat out of inventory.

### VIP profiles

| Method | Path             | Auth         |
| ------ | ---------------- | ------------ |
| GET    | `/api/vips`      | ADMIN/ORG    |
| POST   | `/api/vips`      | ADMIN/ORG    | Upsert by user id |
| DELETE | `/api/vips/{id}` | ADMIN/ORG    |

Tiers: `PLATINUM`, `GOLD`, `SILVER`. Profile carries host info, dietary restrictions, special requests.

---

## Travel Hub

| Method | Path                              | Auth         |
| ------ | --------------------------------- | ------------ |
| GET    | `/api/travel`                     | ADMIN/ORG    | Org-wide queue       |
| GET    | `/api/travel/me`                  | any          | Caller's own         |
| POST   | `/api/travel`                     | any          | Submit               |
| POST   | `/api/travel/{id}/decision`       | ADMIN/ORG    | APPROVED or REJECTED |
| POST   | `/api/travel/{id}/book`           | ADMIN/ORG    | After APPROVED       |
| POST   | `/api/travel/{id}/cancel`         | any          |                      |
| POST   | `/api/travel/{id}/complete`       | ADMIN/ORG    |                      |

Submission:
```json
{ "type": "FLIGHT", "origin": "SFO", "destination": "JFK",
  "departAt": "2026-09-01T08:00:00Z", "returnAt": "2026-09-04T20:00:00Z",
  "notes": "Aisle seat preferred" }
```

State machine: `REQUESTED` → `APPROVED` / `REJECTED` → `BOOKED` → `COMPLETED` (or `CANCELLED` from any non-completed state). Each transition triggers a notification email to the requester.

Booking body: `{ "confirmationRef": "AA1234", "costCents": 45000, "currency": "USD" }`.

---

## Working Bee — staff task management

| Method | Path                                | Auth         |
| ------ | ----------------------------------- | ------------ |
| GET    | `/api/tasks`                        | any          | Filter `?status=…`         |
| GET    | `/api/tasks/me`                     | any          | Tasks assigned to caller   |
| GET    | `/api/tasks/summary`                | any          | Counts per status          |
| POST   | `/api/tasks`                        | ADMIN/ORG    | Create                     |
| PUT    | `/api/tasks/{id}`                   | any          | Status updates by assignee |
| POST   | `/api/tasks/{id}/auto-assign`       | ADMIN/ORG    | Round-robin engine         |
| DELETE | `/api/tasks/{id}`                   | ADMIN/ORG    |                            |

Categories: `SETUP`, `BREAKDOWN`, `AV`, `SECURITY`, `MEDICAL`, `GUEST_SERVICES`, `LOGISTICS`, `OTHER`.
Priorities: `LOW`, `NORMAL`, `HIGH`, `URGENT`.
Statuses: `TODO` → `IN_PROGRESS` → `DONE` (or `BLOCKED` / `CANCELLED`).

### Assignment engine

`POST /api/tasks/{id}/auto-assign` picks the **STAFF** user in the org with the fewest currently-open tasks (TODO + IN_PROGRESS), ties broken by user id. Manual assignment is also supported via `assigneeId` on create/update. Both paths trigger an email notification to the assignee.

### Notifications

Every assignment writes a row into `notifications` (subject `[Working Bee] <task>`) — viewable in the `/api/notifications` endpoint or the **Outbox** tab in the UI.

---

## Access Logs (QR scan)

| Method | Path                | Auth                |
| ------ | ------------------- | ------------------- |
| POST   | `/api/access/scan`  | ADMIN/ORG/STAFF     |
| GET    | `/api/access/logs`  | ADMIN/ORG           | Filter `?qrToken=…` |

Scan body:
```json
{ "qrToken": "PASS-1234ABCD…", "gate": "Main entrance" }
```

The scanner looks up the token against `exhibitor_passes` and decides:

| Outcome           | `granted` | `reason`                 |
| ----------------- | --------- | ------------------------ |
| Token unknown     | `false`   | `Unknown QR token`       |
| Pass revoked      | `false`   | `Pass revoked`           |
| Before validFrom  | `false`   | `Pass not yet valid`     |
| After validTo     | `false`   | `Pass expired`           |
| All checks pass   | `true`    | `OK`                     |

Every scan — pass or fail — writes an `access_logs` row with `holder_name`, `holder_role`, `gate`, `scanned_by`, `granted`, `reason`, and `scanned_at`. The **Access** tab in the UI shows live scans for on-site staff.

---

## End-to-end ops flows (curl)

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@event.local","password":"Admin@1234"}' \
  | python3 -c 'import sys,json; print(json.load(sys.stdin)["data"]["accessToken"])')

# Create + send a campaign
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"name":"Day-of reminder","channel":"EMAIL","audience":"ATTENDEES","subject":"Doors open at 8am","body":"Hi {{firstName}}, see you tomorrow!"}' \
  http://localhost:8080/api/campaigns
curl -s -X POST -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/campaigns/1/send

# Assign a VIP seat
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"userId":4}' http://localhost:8080/api/seats/31/assign

# Submit + approve + book a travel request
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"type":"FLIGHT","origin":"SFO","destination":"JFK","departAt":"2026-09-01T08:00:00Z"}' \
  http://localhost:8080/api/travel
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"status":"APPROVED","notes":"Have a safe flight"}' \
  http://localhost:8080/api/travel/1/decision
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"confirmationRef":"AA1234","costCents":45000}' \
  http://localhost:8080/api/travel/1/book

# Create a task and auto-assign
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"title":"Setup AV in Main Hall","category":"AV","priority":"HIGH","location":"Main Hall","dueAt":"2026-09-02T07:00:00Z"}' \
  http://localhost:8080/api/tasks
curl -s -X POST -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/tasks/1/auto-assign

# Scan a pass at the gate
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"qrToken":"PASS-XXXXXXXX","gate":"Main entrance"}' \
  http://localhost:8080/api/access/scan

# View the cross-cutting notification outbox
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/notifications | python3 -m json.tool
```
