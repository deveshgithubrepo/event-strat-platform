-- ============================================================================
-- Notifications (mock outbox shared by all modules)
-- ============================================================================

CREATE TABLE notifications (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT REFERENCES organizations(id) ON DELETE SET NULL,
    channel         VARCHAR(20) NOT NULL,
    recipient       VARCHAR(255) NOT NULL,
    subject         VARCHAR(255),
    body            TEXT,
    status          VARCHAR(20) NOT NULL DEFAULT 'QUEUED',
    related_type    VARCHAR(80),
    related_id      VARCHAR(80),
    sent_at         TIMESTAMP,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_notifications_org ON notifications(organization_id);
CREATE INDEX idx_notifications_status ON notifications(status);
CREATE INDEX idx_notifications_recipient ON notifications(recipient);

-- ============================================================================
-- Campaign Management
-- ============================================================================

CREATE TABLE campaigns (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name            VARCHAR(255) NOT NULL,
    channel         VARCHAR(20) NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    audience        VARCHAR(40) NOT NULL DEFAULT 'ALL',
    audience_filter JSONB,
    subject         VARCHAR(255),
    body            TEXT,
    scheduled_at    TIMESTAMP,
    sent_at         TIMESTAMP,
    sent_count      BIGINT NOT NULL DEFAULT 0,
    failed_count    BIGINT NOT NULL DEFAULT 0,
    created_by      BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_campaigns_org ON campaigns(organization_id);
CREATE INDEX idx_campaigns_status ON campaigns(status);

-- ============================================================================
-- VIP Seating & Zone Management
-- ============================================================================

CREATE TABLE zones (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name            VARCHAR(120) NOT NULL,
    type            VARCHAR(40) NOT NULL DEFAULT 'GENERAL',
    capacity        INT NOT NULL DEFAULT 0,
    color           VARCHAR(20) DEFAULT '#2563eb',
    description     TEXT,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_zones_org ON zones(organization_id);

CREATE TABLE seats (
    id              BIGSERIAL PRIMARY KEY,
    zone_id         BIGINT NOT NULL REFERENCES zones(id) ON DELETE CASCADE,
    code            VARCHAR(40) NOT NULL,
    row_label       VARCHAR(20),
    seat_number     VARCHAR(20),
    status          VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    assigned_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    assigned_at     TIMESTAMP,
    checked_in_at   TIMESTAMP,
    notes           TEXT,
    UNIQUE (zone_id, code)
);

CREATE INDEX idx_seats_zone ON seats(zone_id);
CREATE INDEX idx_seats_assigned_user ON seats(assigned_user_id);
CREATE INDEX idx_seats_status ON seats(status);

CREATE TABLE vip_profiles (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    tier            VARCHAR(20) NOT NULL DEFAULT 'GOLD',
    host_name       VARCHAR(255),
    host_email      VARCHAR(255),
    special_requests TEXT,
    dietary         VARCHAR(255),
    notes           TEXT,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_vip_profiles_org ON vip_profiles(organization_id);

-- ============================================================================
-- Travel Hub
-- ============================================================================

CREATE TABLE travel_requests (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    type            VARCHAR(20) NOT NULL,
    origin          VARCHAR(255),
    destination     VARCHAR(255),
    depart_at       TIMESTAMP,
    return_at       TIMESTAMP,
    status          VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    confirmation_ref VARCHAR(120),
    cost_cents      BIGINT,
    currency        VARCHAR(8) DEFAULT 'USD',
    notes           TEXT,
    requested_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    approved_at     TIMESTAMP,
    approved_by     BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_travel_user ON travel_requests(user_id);
CREATE INDEX idx_travel_org ON travel_requests(organization_id);
CREATE INDEX idx_travel_status ON travel_requests(status);

-- ============================================================================
-- Working Bee (staff tasks) + Access Logs
-- ============================================================================

CREATE TABLE staff_tasks (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    title           VARCHAR(255) NOT NULL,
    description     TEXT,
    category        VARCHAR(40),
    status          VARCHAR(20) NOT NULL DEFAULT 'TODO',
    priority        VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    assignee_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_by      BIGINT REFERENCES users(id) ON DELETE SET NULL,
    location        VARCHAR(255),
    due_at          TIMESTAMP,
    completed_at    TIMESTAMP,
    completion_notes TEXT,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_staff_tasks_org ON staff_tasks(organization_id);
CREATE INDEX idx_staff_tasks_assignee ON staff_tasks(assignee_user_id);
CREATE INDEX idx_staff_tasks_status ON staff_tasks(status);
CREATE INDEX idx_staff_tasks_due ON staff_tasks(due_at);

CREATE TABLE access_logs (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT REFERENCES organizations(id) ON DELETE SET NULL,
    qr_token        VARCHAR(120) NOT NULL,
    holder_name     VARCHAR(255),
    holder_role     VARCHAR(40),
    gate            VARCHAR(120),
    scanned_by      BIGINT REFERENCES users(id) ON DELETE SET NULL,
    granted         BOOLEAN NOT NULL,
    reason          VARCHAR(255),
    scanned_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_access_logs_org ON access_logs(organization_id);
CREATE INDEX idx_access_logs_token ON access_logs(qr_token);
CREATE INDEX idx_access_logs_scanned_at ON access_logs(scanned_at);

-- ============================================================================
-- Seed: zones + seats + a sample campaign
-- ============================================================================

INSERT INTO zones (organization_id, name, type, capacity, color, description) VALUES
    ((SELECT id FROM organizations WHERE slug = 'platform'), 'Main Hall',  'GENERAL', 500, '#2563eb', 'General attendee seating'),
    ((SELECT id FROM organizations WHERE slug = 'platform'), 'VIP Lounge', 'VIP',      40, '#a855f7', 'Reserved for VIP attendees and sponsors'),
    ((SELECT id FROM organizations WHERE slug = 'platform'), 'Press',      'PRESS',    20, '#f59e0b', 'Press and media seating');

-- Seed a small grid of seats in each zone
DO $$
DECLARE
    z RECORD;
    r INT;
    n INT;
BEGIN
    FOR z IN SELECT id, name FROM zones WHERE name IN ('Main Hall','VIP Lounge','Press') LOOP
        FOR r IN 1..5 LOOP
            FOR n IN 1..6 LOOP
                INSERT INTO seats (zone_id, code, row_label, seat_number, status)
                VALUES (z.id, 'R' || r || '-S' || n, 'R' || r, n::text, 'AVAILABLE');
            END LOOP;
        END LOOP;
    END LOOP;
END $$;

INSERT INTO campaigns (organization_id, name, channel, status, audience, subject, body, created_by)
VALUES (
    (SELECT id FROM organizations WHERE slug = 'platform'),
    'Welcome to TechConf 2026',
    'EMAIL',
    'DRAFT',
    'ALL',
    'Welcome to TechConf 2026',
    E'Hi {{firstName}},\n\nThanks for registering for TechConf 2026. The agenda is now live — check it out and start planning your day.\n\nSee you soon,\nThe TechConf team',
    (SELECT id FROM users WHERE email = 'admin@event-platform.local')
);
