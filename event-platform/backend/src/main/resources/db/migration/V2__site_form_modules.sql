-- ============================================================================
-- Website Builder
-- ============================================================================

CREATE TABLE event_sites (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name            VARCHAR(255) NOT NULL,
    slug            VARCHAR(120) NOT NULL UNIQUE,
    subdomain       VARCHAR(120) UNIQUE,
    description     TEXT,
    primary_color   VARCHAR(20) DEFAULT '#2563eb',
    secondary_color VARCHAR(20) DEFAULT '#1e293b',
    logo_url        VARCHAR(1000),
    favicon_url     VARCHAR(1000),
    theme           VARCHAR(50) NOT NULL DEFAULT 'default',
    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    published_at    TIMESTAMP,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_event_sites_org ON event_sites(organization_id);
CREATE INDEX idx_event_sites_status ON event_sites(status);

CREATE TABLE pages (
    id              BIGSERIAL PRIMARY KEY,
    site_id         BIGINT NOT NULL REFERENCES event_sites(id) ON DELETE CASCADE,
    title           VARCHAR(255) NOT NULL,
    slug            VARCHAR(120) NOT NULL,
    ord             INT NOT NULL DEFAULT 0,
    is_home         BOOLEAN NOT NULL DEFAULT FALSE,
    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    seo_title       VARCHAR(255),
    seo_description VARCHAR(500),
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (site_id, slug)
);

CREATE INDEX idx_pages_site ON pages(site_id);

CREATE TABLE sections (
    id              BIGSERIAL PRIMARY KEY,
    page_id         BIGINT NOT NULL REFERENCES pages(id) ON DELETE CASCADE,
    type            VARCHAR(50) NOT NULL,
    ord             INT NOT NULL DEFAULT 0,
    props           JSONB NOT NULL DEFAULT '{}'::jsonb,
    visible         BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_sections_page ON sections(page_id);

CREATE TABLE media_assets (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name            VARCHAR(255) NOT NULL,
    url             VARCHAR(1000) NOT NULL,
    mime_type       VARCHAR(120),
    size_bytes      BIGINT,
    alt_text        VARCHAR(500),
    uploaded_by     BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_media_org ON media_assets(organization_id);

-- ============================================================================
-- Form Builder
-- ============================================================================

CREATE TABLE forms (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    site_id         BIGINT REFERENCES event_sites(id) ON DELETE SET NULL,
    name            VARCHAR(255) NOT NULL,
    slug            VARCHAR(120) NOT NULL UNIQUE,
    description     TEXT,
    multi_step      BOOLEAN NOT NULL DEFAULT FALSE,
    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    success_message TEXT DEFAULT 'Thank you for your submission.',
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_forms_org ON forms(organization_id);
CREATE INDEX idx_forms_site ON forms(site_id);
CREATE INDEX idx_forms_status ON forms(status);

CREATE TABLE form_fields (
    id              BIGSERIAL PRIMARY KEY,
    form_id         BIGINT NOT NULL REFERENCES forms(id) ON DELETE CASCADE,
    step            INT NOT NULL DEFAULT 1,
    ord             INT NOT NULL DEFAULT 0,
    type            VARCHAR(30) NOT NULL,
    field_key       VARCHAR(80) NOT NULL,
    label           VARCHAR(255) NOT NULL,
    placeholder     VARCHAR(255),
    help_text       VARCHAR(500),
    required        BOOLEAN NOT NULL DEFAULT FALSE,
    options         JSONB NOT NULL DEFAULT '[]'::jsonb,
    validation      JSONB NOT NULL DEFAULT '{}'::jsonb,
    conditional     JSONB,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (form_id, field_key)
);

CREATE INDEX idx_form_fields_form ON form_fields(form_id);

CREATE TABLE form_submissions (
    id                BIGSERIAL PRIMARY KEY,
    form_id           BIGINT NOT NULL REFERENCES forms(id) ON DELETE CASCADE,
    submitter_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    data              JSONB NOT NULL DEFAULT '{}'::jsonb,
    ip_address        VARCHAR(64),
    user_agent        VARCHAR(512),
    submitted_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_submissions_form ON form_submissions(form_id);
CREATE INDEX idx_submissions_at ON form_submissions(submitted_at);

-- ============================================================================
-- Sample data: a published demo site + a "Speaker Application" form
-- ============================================================================

INSERT INTO event_sites (organization_id, name, slug, subdomain, description, primary_color, theme, status, published_at)
VALUES (
    (SELECT id FROM organizations WHERE slug = 'platform'),
    'TechConf 2026',
    'techconf-2026',
    'techconf',
    'The premier event for software engineers and product builders.',
    '#2563eb',
    'default',
    'PUBLISHED',
    CURRENT_TIMESTAMP
);

INSERT INTO pages (site_id, title, slug, ord, is_home, status, seo_title, seo_description)
VALUES (
    (SELECT id FROM event_sites WHERE slug = 'techconf-2026'),
    'Home',
    'home',
    0,
    TRUE,
    'PUBLISHED',
    'TechConf 2026 — The premier conference for builders',
    'Three days of talks, workshops, and networking with the best engineers in the industry.'
);

INSERT INTO sections (page_id, type, ord, props) VALUES
    ((SELECT p.id FROM pages p JOIN event_sites s ON s.id = p.site_id WHERE s.slug='techconf-2026' AND p.slug='home'),
     'HERO', 0,
     '{"title":"TechConf 2026","subtitle":"Three days. 80 speakers. One unforgettable conference.","ctaLabel":"Get tickets","ctaUrl":"#tickets","backgroundUrl":""}'::jsonb),
    ((SELECT p.id FROM pages p JOIN event_sites s ON s.id = p.site_id WHERE s.slug='techconf-2026' AND p.slug='home'),
     'AGENDA', 1,
     '{"title":"Agenda","items":[{"time":"09:00","title":"Opening keynote","speaker":"Ada Lovelace"},{"time":"10:30","title":"Building scalable systems","speaker":"Grace Hopper"}]}'::jsonb),
    ((SELECT p.id FROM pages p JOIN event_sites s ON s.id = p.site_id WHERE s.slug='techconf-2026' AND p.slug='home'),
     'SPEAKERS', 2,
     '{"title":"Speakers","items":[{"name":"Ada Lovelace","role":"Co-founder, Analytical Engine Co.","photo":""},{"name":"Grace Hopper","role":"Distinguished Engineer","photo":""}]}'::jsonb),
    ((SELECT p.id FROM pages p JOIN event_sites s ON s.id = p.site_id WHERE s.slug='techconf-2026' AND p.slug='home'),
     'CTA', 3,
     '{"title":"Want to speak?","subtitle":"We are accepting talk proposals through May 30.","ctaLabel":"Apply now","ctaUrl":"/forms/speaker-application"}'::jsonb);

INSERT INTO forms (organization_id, site_id, name, slug, description, multi_step, status, success_message)
VALUES (
    (SELECT id FROM organizations WHERE slug = 'platform'),
    (SELECT id FROM event_sites WHERE slug = 'techconf-2026'),
    'Speaker Application',
    'speaker-application',
    'Tell us about you and your proposed talk.',
    FALSE,
    'PUBLISHED',
    'Thanks for applying — we will review your proposal within 2 weeks.'
);

INSERT INTO form_fields (form_id, step, ord, type, field_key, label, placeholder, required, options, validation) VALUES
    ((SELECT id FROM forms WHERE slug='speaker-application'),
     1, 0, 'TEXT', 'fullName', 'Full name', 'Ada Lovelace', TRUE, '[]'::jsonb, '{"minLength":2,"maxLength":120}'::jsonb),
    ((SELECT id FROM forms WHERE slug='speaker-application'),
     1, 1, 'EMAIL', 'email', 'Email', 'you@example.com', TRUE, '[]'::jsonb, '{}'::jsonb),
    ((SELECT id FROM forms WHERE slug='speaker-application'),
     1, 2, 'SELECT', 'track', 'Preferred track', NULL, TRUE,
     '[{"label":"Backend","value":"backend"},{"label":"Frontend","value":"frontend"},{"label":"Infra","value":"infra"},{"label":"Product","value":"product"}]'::jsonb,
     '{}'::jsonb),
    ((SELECT id FROM forms WHERE slug='speaker-application'),
     1, 3, 'TEXTAREA', 'abstract', 'Talk abstract', '300 words max', TRUE, '[]'::jsonb,
     '{"minLength":50,"maxLength":2000}'::jsonb),
    ((SELECT id FROM forms WHERE slug='speaker-application'),
     1, 4, 'CHECKBOX', 'consent', 'I agree to the speaker code of conduct', NULL, TRUE, '[]'::jsonb, '{}'::jsonb);
