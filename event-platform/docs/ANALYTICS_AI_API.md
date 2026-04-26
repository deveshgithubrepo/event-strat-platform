# Analytics + AI Layer — API contracts

All endpoints below require `Authorization: Bearer <accessToken>` and the standard `ApiResponse<T>` wrapper applies.

---

## Analytics

Aggregates data live from every module's repositories. No new tables, no caching — the dashboard issues seven parallel calls and all aggregations run in a single read transaction per call.

| Method | Path                                    | Auth         | Description                                  |
| ------ | --------------------------------------- | ------------ | -------------------------------------------- |
| GET    | `/api/analytics/overview`               | ADMIN/ORG    | Top-level KPIs + revenue summary             |
| GET    | `/api/analytics/registrations?days=30`  | ADMIN/ORG    | Daily user-registration time series          |
| GET    | `/api/analytics/revenue?days=30`        | ADMIN/ORG    | Daily revenue captured (cents)               |
| GET    | `/api/analytics/sessions/top?limit=8`   | ADMIN/ORG    | Top sessions by bookmark count               |
| GET    | `/api/analytics/sessions/by-track`      | ADMIN/ORG    | Session count per track                      |
| GET    | `/api/analytics/engagement`             | ADMIN/ORG    | Messages, requests, bookmarks, scans         |
| GET    | `/api/analytics/funnel`                 | ADMIN/ORG    | Registered → Profile → Bookmarked → Checked-in |

`Overview` body:
```json
{
  "totalUsers": 124, "totalAttendees": 89,
  "totalExhibitors": 12, "totalSpeakers": 7, "totalSessions": 23,
  "bookedBooths": 9, "openTasks": 4, "unreadMessages": 18, "submissions": 31,
  "revenue": {
    "capturedCents": 1500000, "pendingCents": 280000, "refundedCents": 0,
    "currency": "USD", "capturedCount": 6, "pendingCount": 1
  }
}
```

The frontend dashboard (`/analytics`) renders **KPI cards · line chart · top-N bar list · funnel · engagement tiles** all from inline SVG — no chart library dependency.

---

## AI Layer

### Configuration

The AI layer reads its configuration from `app.ai.*`. All keys are env-overridable:

```yaml
app:
  ai:
    enabled: true                          # AI_ENABLED
    provider: openai                       # AI_PROVIDER (or "mock")
    openai:
      api-key: ${OPENAI_API_KEY:}          # required for live calls
      base-url: https://api.openai.com/v1  # OPENAI_BASE_URL
      model: gpt-4o-mini                   # OPENAI_MODEL
```

If `OPENAI_API_KEY` is unset, the OpenAI client transparently falls back to a stub that returns deterministic mock responses. The `chat` response carries a `live` boolean so the UI can show whether it's talking to a real model.

To enable live AI:
```bash
OPENAI_API_KEY=sk-... docker-compose up -d --build backend
```

### Endpoints

| Method | Path                                          | Auth         | Description                                      |
| ------ | --------------------------------------------- | ------------ | ------------------------------------------------ |
| POST   | `/api/ai/chat`                                | any          | Conversational assistant                          |
| GET    | `/api/ai/recommendations/sessions?limit=5`    | any          | Heuristic + interest-matched sessions             |
| GET    | `/api/ai/recommendations/connections?limit=5` | any          | Suggested attendees to connect with               |
| POST   | `/api/ai/match`                               | any          | Compatibility analysis between two attendees      |
| POST   | `/api/ai/generate/email`                      | ADMIN/ORG    | Email subject + body for a campaign               |
| POST   | `/api/ai/generate/session-description`        | ADMIN/ORG    | Polished session blurb                            |
| POST   | `/api/ai/generate/bio`                        | ADMIN/ORG    | Speaker bio (50-80 words, third person)           |

Chat body:
```json
{ "message": "What sessions would you recommend?",
  "history": [
    { "role": "user", "content": "..." },
    { "role": "assistant", "content": "..." }
  ] }
```

Match body: `{ "userIdA": 4, "userIdB": 7 }` → returns score (0-100), summary, shared interests, and 3 conversation starters.

Email-gen body:
```json
{ "purpose": "announce keynote",
  "audience": "registered attendees",
  "tone": "warm, professional",
  "keyPoints": "doors open 8am, breakfast served, app required" }
```

Returns `{ "subject": "...", "body": "..." }` with `{{firstName}}` tokens that the **Campaign module** templating already understands — paste it into a campaign and send.

### Recommendation engine

The session and connection recommenders are **heuristic** (not LLM-backed) so they're cheap and don't burn tokens:

- **Sessions**: scores each upcoming session against the user's `interests` list (substring match in title/description/track), excludes already-bookmarked sessions, sorted by score then time.
- **Connections**: scores other attendees by overlapping interests, complementary `lookingFor` ↔ `interests` matches, same company, same location.

The match-making endpoint is hybrid: heuristic for the **score**, LLM for the **summary + conversation starters**.

### Stateless chat

The chat endpoint is intentionally stateless — the frontend passes back the prior conversation as `history`. This avoids storing user conversations server-side (privacy + cost) and lets you wire any UI on top.

To upgrade to vector-retrieved context (RAG), the natural extension point is `ChatAssistantService.chat()` — fetch relevant session/exhibitor/profile snippets and add them to the system prompt before calling the LLM.

---

## UI

### Admin
- `http://localhost:5173/analytics` — full dashboard
- `http://localhost:5173/ai` — assistant chat
- `http://localhost:5173/ai/content` — content generation tools (email · session · bio)

### Attendee
- The mobile attendee app shows two new "✨ Recommended for you" sections on the home screen (sessions + people).
- A floating 🤖 button bottom-right opens a compact assistant chat.

---

## End-to-end curl

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@event.local","password":"Admin@1234"}' \
  | python3 -c 'import sys,json; print(json.load(sys.stdin)["data"]["accessToken"])')

# Analytics
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/analytics/overview     | python3 -m json.tool
curl -s -H "Authorization: Bearer $TOKEN" "http://localhost:8080/api/analytics/registrations?days=14" | python3 -m json.tool
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/analytics/funnel       | python3 -m json.tool

# AI chat (mock until OPENAI_API_KEY is set)
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"message":"What sessions would you recommend for someone interested in distributed systems?"}' \
  http://localhost:8080/api/ai/chat | python3 -m json.tool

# AI session recommendations
curl -s -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/api/ai/recommendations/sessions?limit=5" | python3 -m json.tool

# Generate a campaign email
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"purpose":"day-of reminder","audience":"attendees","keyPoints":"doors open 8am, app required"}' \
  http://localhost:8080/api/ai/generate/email | python3 -m json.tool
```
