# Class Booking API

Backend service for a global live-learning platform where teachers create class offerings and parents book them across timezones.

## Tech Stack

| Layer | Choice |
|-------|--------|
| Language | Java 17 |
| Framework | Spring Boot 3.2 |
| Database | PostgreSQL |
| Auth | JWT (jjwt 0.11) |
| Migrations | Flyway |
| API Docs | Swagger / SpringDoc OpenAPI |
| Build | Maven |

---

## Setup Instructions

### Prerequisites
- Java 17+
- Maven 3.8+
- PostgreSQL 14+

### 1. Create the database

```sql
CREATE DATABASE classbook;
```

### 2. Configure environment variables

Copy `.env.example` to `.env` and fill in your values:

```bash
cp .env.example .env
```

| Variable | Description | Default |
|----------|-------------|---------|
| `DB_URL` | PostgreSQL JDBC URL | `jdbc:postgresql://localhost:5432/classbook` |
| `DB_USERNAME` | DB username | `postgres` |
| `DB_PASSWORD` | DB password | `postgres` |
| `JWT_SECRET` | HS256 signing key (min 32 chars) | see `.env.example` |
| `JWT_EXPIRATION_MS` | Token TTL in ms | `86400000` (24h) |
| `PORT` | Server port | `8080` |

### 3. Run

```bash
mvn spring-boot:run
```

Flyway automatically applies `V1__init_schema.sql` on first startup.

### 4. Swagger UI

```
http://localhost:8080/swagger-ui.html
```

---

## API Documentation

All endpoints under `/api/teacher/**` require a JWT from a **TEACHER** account.  
All endpoints under `/api/parent/**` require a JWT from a **PARENT** account.  
Pass token as: `Authorization: Bearer <token>`

### Authentication

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/auth/register` | Register teacher or parent |
| `POST` | `/api/auth/login` | Login, receive JWT |

**Register body:**
```json
{
  "name": "Alice",
  "email": "alice@example.com",
  "password": "secret123",
  "role": "PARENT",
  "timezone": "America/New_York"
}
```
> `timezone` required for `PARENT` role only. Must be a valid IANA ID (e.g. `Asia/Kolkata`, `America/New_York`).

---

### Teacher APIs

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/teacher/offerings` | Create an offering |
| `POST` | `/api/teacher/offerings/{id}/sessions` | Add a session to an offering |
| `GET` | `/api/teacher/offerings` | List all my offerings with sessions |

**Create offering body:**
```json
{
  "title": "Minecraft Coding — Saturday Batch",
  "description": "8-week beginner course",
  "maxStudents": 20
}
```

**Add session body:**
```json
{
  "startTime": "2024-06-07T18:00:00+05:30",
  "endTime": "2024-06-07T19:00:00+05:30"
}
```
> Times are ISO-8601 with timezone offset. Stored as UTC internally.

---

### Parent APIs

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/api/parent/offerings` | Browse available offerings |
| `POST` | `/api/parent/bookings/{offeringId}` | Book an offering (all sessions) |
| `GET` | `/api/parent/bookings` | View my active bookings |

> Session times in all parent responses are shown in the **parent's registered timezone**.

---

## Database Schema

```
users
  id, name, email, password_hash, role (TEACHER|PARENT), timezone, created_at

offerings
  id, title, description, teacher_id → users, max_students, created_at

sessions
  id, offering_id → offerings, start_time_utc, end_time_utc, created_at
  CHECK (end_time_utc > start_time_utc)

bookings
  id, parent_id → users, offering_id → offerings, status (ACTIVE), booked_at
  UNIQUE (parent_id, offering_id)
```

---

## Assumptions

1. Teachers do not need a timezone — they input session times as ISO-8601 with their offset.
2. Parents book entire offerings, not individual sessions.
3. Booking is only possible if the offering has available spots (`bookedCount < maxStudents`).
4. No cancellation flow in scope (not required by spec).
5. `GET /api/parent/offerings` shows only offerings with available spots.

---

## Concurrency Handling

Concurrent bookings are handled via **pessimistic locking** (`SELECT FOR UPDATE`) inside a single `@Transactional` block.

Two locks are acquired in fixed order to prevent deadlocks:

1. **Offering row lock** — serializes multiple parents booking the same offering simultaneously. Ensures the capacity check (`countByOfferingIdAndStatus`) is accurate.
2. **Parent user row lock** — serializes concurrent requests from the same parent (e.g., two tabs booking simultaneously). Ensures the session conflict query sees all committed bookings before proceeding.

This guarantees:
- No over-capacity bookings
- No time-conflict bookings, even under concurrent load

---

## Timezone Handling

- All session times stored as `TIMESTAMPTZ` (UTC) in PostgreSQL.
- Teacher input: ISO-8601 strings with offset (e.g. `2024-06-07T18:00:00+05:30`) — Jackson converts to `Instant` (UTC).
- Parent responses: sessions converted from UTC to the parent's `timezone` field using `ZoneId.of(parent.getTimezone())`.
- Teacher responses: sessions shown in UTC.

---

## Running Locally — Quick Demo

```bash
# 1. Register a teacher
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Bob","email":"bob@school.com","password":"pass123","role":"TEACHER"}'

# 2. Create an offering (use teacher token)
curl -X POST http://localhost:8080/api/teacher/offerings \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"title":"Python Coding","maxStudents":10}'

# 3. Register a parent in New York timezone
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Alice","email":"alice@home.com","password":"pass123","role":"PARENT","timezone":"America/New_York"}'

# 4. Browse offerings (times shown in America/New_York)
curl http://localhost:8080/api/parent/offerings \
  -H "Authorization: Bearer <PARENT_TOKEN>"
```
