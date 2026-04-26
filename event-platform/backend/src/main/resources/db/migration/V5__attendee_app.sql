-- ============================================================================
-- Attendee profiles (extends users with attendee-specific fields)
-- ============================================================================

CREATE TABLE attendee_profiles (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    organization_id BIGINT REFERENCES organizations(id) ON DELETE SET NULL,
    headline        VARCHAR(255),
    company         VARCHAR(255),
    role_title      VARCHAR(255),
    location        VARCHAR(255),
    interests       JSONB NOT NULL DEFAULT '[]'::jsonb,
    looking_for     JSONB NOT NULL DEFAULT '[]'::jsonb,
    badge_token     VARCHAR(120) NOT NULL UNIQUE,
    allow_networking BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_attendee_profiles_user ON attendee_profiles(user_id);
CREATE INDEX idx_attendee_profiles_org ON attendee_profiles(organization_id);

-- ============================================================================
-- One-time-password codes for passwordless login
-- ============================================================================

CREATE TABLE otp_codes (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(255) NOT NULL,
    code            VARCHAR(10) NOT NULL,
    purpose         VARCHAR(40) NOT NULL DEFAULT 'LOGIN',
    expires_at      TIMESTAMP NOT NULL,
    used            BOOLEAN NOT NULL DEFAULT FALSE,
    attempts        INT NOT NULL DEFAULT 0,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_otp_email ON otp_codes(email);
CREATE INDEX idx_otp_expires ON otp_codes(expires_at);

-- ============================================================================
-- Agenda — personal session bookmarks per user
-- ============================================================================

CREATE TABLE agenda_items (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    session_id      BIGINT NOT NULL REFERENCES sessions(id) ON DELETE CASCADE,
    bookmarked_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reminder_at     TIMESTAMP,
    attended        BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (user_id, session_id)
);

CREATE INDEX idx_agenda_user ON agenda_items(user_id);
CREATE INDEX idx_agenda_session ON agenda_items(session_id);

-- ============================================================================
-- Meeting / networking requests
-- ============================================================================

CREATE TABLE meeting_requests (
    id              BIGSERIAL PRIMARY KEY,
    sender_id       BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    recipient_id    BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    message         TEXT,
    proposed_at     TIMESTAMP,
    location        VARCHAR(255),
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    responded_at    TIMESTAMP,
    CHECK (sender_id <> recipient_id)
);

CREATE INDEX idx_meeting_sender ON meeting_requests(sender_id);
CREATE INDEX idx_meeting_recipient ON meeting_requests(recipient_id);
CREATE INDEX idx_meeting_status ON meeting_requests(status);

-- ============================================================================
-- Chat messages (1:1 between any two users)
-- ============================================================================

CREATE TABLE chat_messages (
    id              BIGSERIAL PRIMARY KEY,
    sender_id       BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    recipient_id    BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    body            TEXT NOT NULL,
    sent_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at         TIMESTAMP,
    CHECK (sender_id <> recipient_id)
);

-- Index that makes it fast to fetch the conversation between two users
-- regardless of who's sender vs recipient.
CREATE INDEX idx_chat_pair_time ON chat_messages
    (LEAST(sender_id, recipient_id), GREATEST(sender_id, recipient_id), sent_at);
CREATE INDEX idx_chat_recipient_unread ON chat_messages(recipient_id) WHERE read_at IS NULL;
