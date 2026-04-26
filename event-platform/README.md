# Event Management Platform — Foundation

Enterprise-grade Event Management Platform foundation with **Spring Boot** backend, **React + Vite + Tailwind** frontend, **PostgreSQL** database, and **Kafka** for async workflows. Multi-tenant ready, JWT-secured, role-based.

## Stack

| Layer       | Technology                                                 |
| ----------- | ---------------------------------------------------------- |
| Backend     | Java 17, Spring Boot 3.2, Spring Security, Spring Data JPA |
| Frontend    | React 18, TypeScript, Vite, Tailwind CSS, React Router     |
| Database    | PostgreSQL 16 (Flyway-managed schema)                      |
| Auth        | JWT access tokens + opaque refresh tokens (rotation)       |
| Messaging   | Apache Kafka                                               |
| Build/Infra | Maven, Docker, Docker Compose                              |

## Layout

```
event-platform/
├── docker-compose.yml
├── backend/
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/main/java/com/events/platform/
│       ├── EventPlatformApplication.java
│       ├── auth/      # signup, login, JWT, refresh tokens
│       ├── user/      # users, roles, organizations
│       ├── common/    # response wrappers, exceptions, audit, pagination
│       └── config/    # Security, CORS, Kafka, JPA auditing
└── frontend/
    ├── package.json
    ├── Dockerfile
    └── src/modules/
        ├── auth/      # AuthContext, Login, Signup, Dashboard, ProtectedRoute
        └── common/    # api client, types
```

## Run with Docker Compose

```bash
cd event-platform
docker-compose up --build
```

This brings up:
- PostgreSQL on `localhost:5432` (db `event_platform`, user `event_user`, pass `event_pass`)
- Zookeeper + Kafka on `localhost:9092`
- Backend on `http://localhost:8080`
- Frontend on `http://localhost:5173`

Flyway runs `V1__init_schema.sql` automatically on first startup, creating tables and seeding:
- 6 roles (`ADMIN`, `ORGANIZER`, `ATTENDEE`, `EXHIBITOR`, `STAFF`, `VIP`)
- One `Platform` organization
- One bootstrap admin: **admin@event-platform.local** / **password**

> Change the seeded admin password and the `JWT_SECRET` in any non-dev environment.

## API surface

All responses are wrapped:

```json
{ "success": true, "data": { ... }, "timestamp": "2026-04-26T..." }
```

### Public

| Method | Path                  | Body                                                                       |
| ------ | --------------------- | -------------------------------------------------------------------------- |
| POST   | `/api/auth/signup`    | `{ email, password, firstName?, lastName?, organizationSlug?, roles? }`    |
| POST   | `/api/auth/login`     | `{ email, password }`                                                      |
| POST   | `/api/auth/refresh`   | `{ refreshToken }`                                                         |
| POST   | `/api/auth/logout`    | `{ refreshToken }`                                                         |

> `roles` cannot include `ADMIN` on signup — admins are provisioned, not self-claimed.

### Authenticated (Bearer access token)

| Method | Path                          | Required role        |
| ------ | ----------------------------- | -------------------- |
| GET    | `/api/auth/me`                | any                  |
| GET    | `/api/users/me`               | any                  |
| PUT    | `/api/users/me`               | any                  |
| GET    | `/api/users/{id}`             | `ADMIN`, `ORGANIZER` |
| GET    | `/api/users`                  | `ADMIN`              |
| POST   | `/api/users/{id}/disable`     | `ADMIN`              |
| POST   | `/api/users/{id}/enable`      | `ADMIN`              |
| GET    | `/api/organizations/{id}`     | any                  |
| POST   | `/api/organizations`          | `ADMIN`              |

Pagination params: `?page=0&size=20&sort=createdAt,desc` (max page size 200).

## Auth flow

1. `POST /api/auth/signup` or `/login` → returns `{ accessToken, refreshToken, ... }`.
2. Send `Authorization: Bearer <accessToken>` on subsequent calls.
3. On 401 from a protected endpoint, the frontend silently calls `/api/auth/refresh`, gets a fresh pair, and retries the original request.
4. Refresh tokens are **rotated**: each use revokes the old token and issues a new one. Logout revokes the current refresh token.

## Kafka topics

The backend publishes to:
- `audit.events` — every audit log entry
- `user.events` — reserved for downstream user lifecycle events

Topics auto-create with 3 partitions / 1 replica for dev.

## Development (without Docker)

### Prerequisites
- Java 17, Maven 3.9+
- Node 20+
- A running PostgreSQL and Kafka (or use `docker-compose up postgres kafka zookeeper`)

### Backend
```bash
cd backend
mvn spring-boot:run
```

### Frontend
```bash
cd frontend
npm install
npm run dev
```

## Notes on the foundation

- **Multi-tenant ready** via `organizations` table; users belong to an org (nullable for platform admins).
- **Roles** are stored relationally with a join table — a single user can hold multiple roles.
- **JPA auditing** populates `created_at` / `updated_at` on `User` and `Organization`.
- **Audit log** is decoupled (`@Transactional(REQUIRES_NEW)`) so audit failures never roll back business transactions, and is fanned out to Kafka best-effort.
- **Global exception handler** maps domain exceptions (`ResourceNotFoundException`, `ConflictException`, `BadRequestException`, `UnauthorizedException`) to HTTP statuses with a uniform `ApiResponse` body.
- **Request logging filter** assigns/propagates `X-Request-Id` and logs every request's method, path, status, and elapsed time.
