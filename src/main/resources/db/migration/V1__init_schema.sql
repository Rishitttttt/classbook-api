CREATE TABLE users (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(255)        NOT NULL,
    email       VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255)      NOT NULL,
    role        VARCHAR(20)         NOT NULL,
    timezone    VARCHAR(100),
    created_at  TIMESTAMPTZ         NOT NULL DEFAULT NOW()
);

CREATE TABLE offerings (
    id           BIGSERIAL PRIMARY KEY,
    title        VARCHAR(255) NOT NULL,
    description  TEXT,
    teacher_id   BIGINT       NOT NULL REFERENCES users(id),
    max_students INTEGER      NOT NULL DEFAULT 30,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE sessions (
    id             BIGSERIAL PRIMARY KEY,
    offering_id    BIGINT      NOT NULL REFERENCES offerings(id) ON DELETE CASCADE,
    start_time_utc TIMESTAMPTZ NOT NULL,
    end_time_utc   TIMESTAMPTZ NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_session_times CHECK (end_time_utc > start_time_utc)
);

CREATE TABLE bookings (
    id           BIGSERIAL PRIMARY KEY,
    parent_id    BIGINT      NOT NULL REFERENCES users(id),
    offering_id  BIGINT      NOT NULL REFERENCES offerings(id),
    status       VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    booked_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_parent_offering UNIQUE (parent_id, offering_id)
);

CREATE INDEX idx_sessions_offering  ON sessions(offering_id);
CREATE INDEX idx_sessions_time      ON sessions(start_time_utc, end_time_utc);
CREATE INDEX idx_bookings_parent    ON bookings(parent_id);
CREATE INDEX idx_bookings_offering  ON bookings(offering_id);
CREATE INDEX idx_bookings_status    ON bookings(status);
