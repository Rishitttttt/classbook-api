# Class Booking API

Backend service for a global live-learning platform where teachers create class offerings and parents book them across timezones.

---

## Tech Stack

| Layer       | Choice                  |
|-------------|-------------------------|
| Language    | Java 17                 |
| Framework   | Spring Boot 3.2         |
| Database    | PostgreSQL              |
| Auth        | JWT (jjwt 0.11)         |
| Migrations  | Flyway                  |
| API Docs    | Swagger / SpringDoc     |
| Build       | Maven                   |
| Container   | Docker + Docker Compose |

---

## Setup Instructions

### Prerequisites
- Docker Desktop installed and running
- That's it — no Java or PostgreSQL needed locally

---

### Option 1 — Run with Docker (Recommended)

```bash
docker-compose up -d
```

Both containers start automatically:
- **postgres** — PostgreSQL on port 5432
- **app** — Spring Boot on port 8081

Flyway automatically applies the schema on first startup.

---

### Option 2 — Run Locally (without Docker)

**Prerequisites:**
- Java 17+
- Maven 3.8+
- PostgreSQL 14+

**1. Create the database**
```sql
CREATE DATABASE classbook;
```

**2. Configure environment variables**
```bash
cp .env.example .env
```

**3. Run**
```bash
mvn spring-boot:run
```

---

## Environment Variables

| Variable          | Description                  | Default                                      |
|-------------------|------------------------------|----------------------------------------------|
| DB_URL            | PostgreSQL JDBC URL          | jdbc:postgresql://localhost:5432/classbook   |
| DB_USERNAME       | DB username                  | postgres                                     |
| DB_PASSWORD       | DB password                  | postgres                                     |
| JWT_SECRET        | HS256 signing key (min 32 chars) | see .env.example                         |
| JWT_EXPIRATION_MS | Token TTL in milliseconds    | 86400000 (24h)                               |
| PORT              | Server port                  | 8081                                         |

---

## API Documentation

Swagger UI: `http://localhost:8081/swagger-ui.html`  
Swagger JSON: `http://localhost:8081/v3/api-docs`

All endpoints under `/api/teacher/**` require a JWT from a **TEACHER** account.  
All endpoints under `/api/parent/**` require a JWT from a **PARENT** account.  
Pass token as: `Authorization: Bearer <token>`

---

### Authentication

| Method | Path                | Description                  |
|--------|---------------------|------------------------------|
| POST   | /api/auth/register  | Register teacher or parent   |
| POST   | /api/auth/login     | Login and receive JWT token  |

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
> `timezone` is required for PARENT role. Must be a valid IANA timezone ID (e.g. `Asia/Kolkata`, `America/New_York`). Teachers do not need a timezone — they input session times as ISO-8601 with their own offset.

---

### Teacher APIs

| Method | Path                                  | Description                        |
|--------|---------------------------------------|------------------------------------|
| POST   | /api/teacher/offerings                | Create a new offering              |
| POST   | /api/teacher/offerings/{id}/sessions  | Add a session to an offering       |
| GET    | /api/teacher/offerings                | List all my offerings with sessions|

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
  "startTime": "2025-08-02T18:00:00+05:30",
  "endTime": "2025-08-02T19:00:00+05:30"
}
```
> Times are ISO-8601 with timezone offset. Stored as UTC internally.

---

### Parent APIs

| Method | Path                              | Description                              |
|--------|-----------------------------------|------------------------------------------|
| GET    | /api/parent/offerings             | Browse available offerings               |
| POST   | /api/parent/bookings/{offeringId} | Book an offering (all sessions at once)  |
| GET    | /api/parent/bookings              | View my active bookings                  |

> Session times in all parent responses are shown in the parent's registered timezone automatically.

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

- Teachers do not need a timezone — they input session times as ISO-8601 with their offset.
- Parents book entire offerings, not individual sessions.
- Booking is only possible if the offering has available spots (`bookedCount < maxStudents`).
- No cancellation flow in scope (not required by spec).
- `GET /api/parent/offerings` shows only offerings with available spots.

---

## Concurrency Handling

Concurrent bookings are handled via **pessimistic locking** (`SELECT FOR UPDATE`) inside a single `@Transactional` block.

Two locks are acquired in fixed order to prevent deadlocks:

1. **Offering row lock** — serializes multiple parents booking the same offering simultaneously. Ensures the capacity check (`countByOfferingIdAndStatus`) is accurate.
2. **Parent user row lock** — serializes concurrent requests from the same parent (e.g. two tabs booking simultaneously). Ensures the session conflict query sees all committed bookings before proceeding.

This guarantees:
- No over-capacity bookings
- No time-conflict bookings, even under concurrent load

---

## Timezone Handling

- All session times stored as `TIMESTAMPTZ` (UTC) in PostgreSQL.
- **Teacher input:** ISO-8601 strings with offset (e.g. `2025-08-02T18:00:00+05:30`) — Jackson converts to `Instant` (UTC) automatically.
- **Parent responses:** Sessions converted from UTC → parent's timezone using `ZoneId.of(parent.getTimezone())`.
- **Teacher responses:** Sessions shown in UTC.

---

## Quick Demo (curl)

```bash
# 1. Register a teacher
curl -X POST http://localhost:8081/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Bob","email":"bob@school.com","password":"pass123","role":"TEACHER"}'

# 2. Create an offering (use teacher token)
curl -X POST http://localhost:8081/api/teacher/offerings \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"title":"Python Coding","maxStudents":10}'

# 3. Register a parent in New York timezone
curl -X POST http://localhost:8081/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Alice","email":"alice@home.com","password":"pass123","role":"PARENT","timezone":"America/New_York"}'

# 4. Browse offerings (times shown in America/New_York)
curl http://localhost:8081/api/parent/offerings \
  -H "Authorization: Bearer <PARENT_TOKEN>"
```

---

## Resetting the Database

```bash
# Wipe all data and restart fresh
docker-compose down -v
docker-compose up -d
```
