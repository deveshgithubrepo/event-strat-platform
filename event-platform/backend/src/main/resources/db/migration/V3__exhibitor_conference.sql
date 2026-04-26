-- ============================================================================
-- Exhibitor Portal
-- ============================================================================

CREATE TABLE exhibitors (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_id         BIGINT REFERENCES users(id) ON DELETE SET NULL,
    company_name    VARCHAR(255) NOT NULL,
    contact_email   VARCHAR(255) NOT NULL,
    contact_phone   VARCHAR(40),
    website         VARCHAR(500),
    logo_url        VARCHAR(1000),
    description     TEXT,
    status          VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_exhibitors_org ON exhibitors(organization_id);
CREATE INDEX idx_exhibitors_user ON exhibitors(user_id);

CREATE TABLE booths (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    code            VARCHAR(40) NOT NULL UNIQUE,
    zone            VARCHAR(80),
    size_sqm        NUMERIC(8,2),
    price_cents     BIGINT NOT NULL DEFAULT 0,
    currency        VARCHAR(8) NOT NULL DEFAULT 'USD',
    status          VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_booths_org ON booths(organization_id);
CREATE INDEX idx_booths_status ON booths(status);

CREATE TABLE booth_bookings (
    id              BIGSERIAL PRIMARY KEY,
    booth_id        BIGINT NOT NULL REFERENCES booths(id) ON DELETE CASCADE,
    exhibitor_id    BIGINT NOT NULL REFERENCES exhibitors(id) ON DELETE CASCADE,
    status          VARCHAR(20) NOT NULL DEFAULT 'RESERVED',
    notes           TEXT,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX idx_one_active_booking_per_booth
    ON booth_bookings(booth_id) WHERE status IN ('RESERVED','PAID');
CREATE INDEX idx_booth_bookings_exhibitor ON booth_bookings(exhibitor_id);

CREATE TABLE payments (
    id              BIGSERIAL PRIMARY KEY,
    booking_id      BIGINT NOT NULL REFERENCES booth_bookings(id) ON DELETE CASCADE,
    amount_cents    BIGINT NOT NULL,
    currency        VARCHAR(8) NOT NULL DEFAULT 'USD',
    status          VARCHAR(20) NOT NULL DEFAULT 'INITIATED',
    provider        VARCHAR(40) NOT NULL DEFAULT 'mock',
    provider_ref    VARCHAR(120),
    captured_at     TIMESTAMP,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_payments_booking ON payments(booking_id);

CREATE TABLE exhibitor_documents (
    id              BIGSERIAL PRIMARY KEY,
    exhibitor_id    BIGINT NOT NULL REFERENCES exhibitors(id) ON DELETE CASCADE,
    name            VARCHAR(255) NOT NULL,
    url             VARCHAR(1000) NOT NULL,
    doc_type        VARCHAR(40),
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    notes           TEXT,
    uploaded_by     BIGINT REFERENCES users(id) ON DELETE SET NULL,
    uploaded_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_exhibitor_docs_exhibitor ON exhibitor_documents(exhibitor_id);

CREATE TABLE exhibitor_passes (
    id              BIGSERIAL PRIMARY KEY,
    exhibitor_id    BIGINT NOT NULL REFERENCES exhibitors(id) ON DELETE CASCADE,
    holder_name     VARCHAR(255) NOT NULL,
    holder_email    VARCHAR(255),
    role            VARCHAR(40) NOT NULL DEFAULT 'STAFF',
    qr_token        VARCHAR(120) NOT NULL UNIQUE,
    valid_from      DATE,
    valid_to        DATE,
    revoked         BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_passes_exhibitor ON exhibitor_passes(exhibitor_id);

-- ============================================================================
-- Conference Management
-- ============================================================================

CREATE TABLE tracks (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name            VARCHAR(120) NOT NULL,
    slug            VARCHAR(120) NOT NULL,
    description     TEXT,
    color           VARCHAR(20) DEFAULT '#2563eb',
    ord             INT NOT NULL DEFAULT 0,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (organization_id, slug)
);

CREATE INDEX idx_tracks_org ON tracks(organization_id);

CREATE TABLE topics (
    id              BIGSERIAL PRIMARY KEY,
    track_id        BIGINT NOT NULL REFERENCES tracks(id) ON DELETE CASCADE,
    name            VARCHAR(120) NOT NULL,
    description     TEXT
);

CREATE INDEX idx_topics_track ON topics(track_id);

CREATE TABLE speakers (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_id         BIGINT REFERENCES users(id) ON DELETE SET NULL,
    name            VARCHAR(255) NOT NULL,
    email           VARCHAR(255),
    title           VARCHAR(255),
    company         VARCHAR(255),
    bio             TEXT,
    photo_url       VARCHAR(1000),
    twitter         VARCHAR(120),
    linkedin        VARCHAR(255),
    website         VARCHAR(500),
    featured        BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_speakers_org ON speakers(organization_id);

CREATE TABLE abstracts (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    submitter_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    track_id        BIGINT REFERENCES tracks(id) ON DELETE SET NULL,
    title           VARCHAR(255) NOT NULL,
    summary         VARCHAR(1000),
    body            TEXT NOT NULL,
    status          VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    decision_notes  TEXT,
    submitted_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decided_at      TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_abstracts_org ON abstracts(organization_id);
CREATE INDEX idx_abstracts_status ON abstracts(status);
CREATE INDEX idx_abstracts_track ON abstracts(track_id);

CREATE TABLE reviews (
    id              BIGSERIAL PRIMARY KEY,
    abstract_id     BIGINT NOT NULL REFERENCES abstracts(id) ON DELETE CASCADE,
    reviewer_user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    score           INT,
    recommendation  VARCHAR(20),
    comments        TEXT,
    submitted_at    TIMESTAMP,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (abstract_id, reviewer_user_id)
);

CREATE INDEX idx_reviews_abstract ON reviews(abstract_id);
CREATE INDEX idx_reviews_reviewer ON reviews(reviewer_user_id);

CREATE TABLE sessions (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    track_id        BIGINT REFERENCES tracks(id) ON DELETE SET NULL,
    abstract_id     BIGINT REFERENCES abstracts(id) ON DELETE SET NULL,
    title           VARCHAR(255) NOT NULL,
    description     TEXT,
    starts_at       TIMESTAMP NOT NULL,
    ends_at         TIMESTAMP NOT NULL,
    room            VARCHAR(120),
    capacity        INT,
    status          VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (ends_at > starts_at)
);

CREATE INDEX idx_sessions_org ON sessions(organization_id);
CREATE INDEX idx_sessions_track ON sessions(track_id);
CREATE INDEX idx_sessions_starts_at ON sessions(starts_at);

CREATE TABLE session_speakers (
    session_id      BIGINT NOT NULL REFERENCES sessions(id) ON DELETE CASCADE,
    speaker_id      BIGINT NOT NULL REFERENCES speakers(id) ON DELETE CASCADE,
    PRIMARY KEY (session_id, speaker_id)
);

-- ============================================================================
-- Seed: a few tracks, booths, and one demo exhibitor + speaker
-- ============================================================================

INSERT INTO tracks (organization_id, name, slug, description, color, ord) VALUES
    ((SELECT id FROM organizations WHERE slug = 'platform'), 'Backend',  'backend',  'Server-side, distributed systems, infra', '#2563eb', 0),
    ((SELECT id FROM organizations WHERE slug = 'platform'), 'Frontend', 'frontend', 'UI, design systems, accessibility',       '#10b981', 1),
    ((SELECT id FROM organizations WHERE slug = 'platform'), 'AI/ML',    'ai-ml',    'Applied ML, LLMs, evaluation',            '#8b5cf6', 2),
    ((SELECT id FROM organizations WHERE slug = 'platform'), 'Product',  'product',  'PM, research, growth',                    '#f59e0b', 3);

INSERT INTO booths (organization_id, code, zone, size_sqm, price_cents, currency, status) VALUES
    ((SELECT id FROM organizations WHERE slug = 'platform'), 'A-01', 'Hall A',  9.00,   150000, 'USD', 'AVAILABLE'),
    ((SELECT id FROM organizations WHERE slug = 'platform'), 'A-02', 'Hall A',  9.00,   150000, 'USD', 'AVAILABLE'),
    ((SELECT id FROM organizations WHERE slug = 'platform'), 'A-03', 'Hall A', 18.00,   280000, 'USD', 'AVAILABLE'),
    ((SELECT id FROM organizations WHERE slug = 'platform'), 'B-01', 'Hall B',  9.00,   150000, 'USD', 'AVAILABLE'),
    ((SELECT id FROM organizations WHERE slug = 'platform'), 'B-02', 'Hall B', 18.00,   280000, 'USD', 'AVAILABLE'),
    ((SELECT id FROM organizations WHERE slug = 'platform'), 'B-03', 'Hall B', 36.00,   500000, 'USD', 'AVAILABLE');

INSERT INTO speakers (organization_id, name, email, title, company, bio, featured) VALUES
    ((SELECT id FROM organizations WHERE slug = 'platform'),
     'Ada Lovelace', 'ada@example.com', 'Co-founder', 'Analytical Engine Co.',
     'Working on the first general-purpose mechanical computer.', TRUE),
    ((SELECT id FROM organizations WHERE slug = 'platform'),
     'Grace Hopper', 'grace@example.com', 'Distinguished Engineer', 'Navy',
     'Compilers, COBOL, and convincing engineers that nanoseconds are real.', TRUE);
