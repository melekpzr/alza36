-- ============ user modülü ============
CREATE TABLE app_user (
    id                UUID PRIMARY KEY,
    email             VARCHAR(320) NOT NULL UNIQUE,
    display_name      VARCHAR(200),
    time_zone         VARCHAR(64)  NOT NULL DEFAULT 'Europe/Istanbul',
    notify_at         TIME         NOT NULL DEFAULT '08:00',
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- ============ catalog modülü (alanlar, konular, soru havuzu) ============
CREATE TABLE field (
    id          UUID PRIMARY KEY,
    slug        VARCHAR(100) NOT NULL UNIQUE,   -- ör. 'microservices', 'cocuk-gelisimi'
    name        VARCHAR(200) NOT NULL
);

CREATE TABLE topic (
    id          UUID PRIMARY KEY,
    field_id    UUID NOT NULL REFERENCES field(id),
    slug        VARCHAR(100) NOT NULL,
    name        VARCHAR(200) NOT NULL,
    UNIQUE (field_id, slug)
);

CREATE TABLE question (
    id              UUID PRIMARY KEY,
    topic_id        UUID         NOT NULL REFERENCES topic(id),
    type            VARCHAR(30)  NOT NULL,          -- MULTIPLE_CHOICE, TRUE_FALSE, SCENARIO, OPEN_ENDED
    difficulty      SMALLINT     NOT NULL CHECK (difficulty BETWEEN 1 AND 5),
    prompt          TEXT         NOT NULL,
    options         JSONB,                          -- çoktan seçmeli şıklar
    correct_answer  TEXT         NOT NULL,
    explanation     TEXT         NOT NULL,          -- kısa açıklama (cevap sonrası)
    status          VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',  -- DRAFT, VERIFIED, FLAGGED, RETIRED
    flag_count      INT          NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_question_topic_status ON question(topic_id, status);

-- ============ learning modülü (abonelik, tekrar, günlük set) ============
CREATE TABLE topic_subscription (
    user_id     UUID NOT NULL REFERENCES app_user(id),
    topic_id    UUID NOT NULL REFERENCES topic(id),
    level       SMALLINT NOT NULL DEFAULT 2,       -- seviye testinden gelir (1-5)
    PRIMARY KEY (user_id, topic_id)
);

-- Her (kullanıcı, soru) çifti için SM-2 tekrar durumu
CREATE TABLE review_item (
    user_id         UUID          NOT NULL REFERENCES app_user(id),
    question_id     UUID          NOT NULL REFERENCES question(id),
    ease_factor     NUMERIC(4,2)  NOT NULL DEFAULT 2.50,
    interval_days   INT           NOT NULL DEFAULT 0,
    repetitions     INT           NOT NULL DEFAULT 0,
    due_date        DATE          NOT NULL,
    PRIMARY KEY (user_id, question_id)
);
CREATE INDEX idx_review_due ON review_item(user_id, due_date);

CREATE TABLE daily_set (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL REFERENCES app_user(id),
    set_date    DATE NOT NULL,
    completed   BOOLEAN NOT NULL DEFAULT false,
    UNIQUE (user_id, set_date)
);

CREATE TABLE daily_set_item (
    daily_set_id    UUID NOT NULL REFERENCES daily_set(id),
    question_id     UUID NOT NULL REFERENCES question(id),
    position        SMALLINT NOT NULL,
    PRIMARY KEY (daily_set_id, question_id)
);

CREATE TABLE answer (
    id              UUID PRIMARY KEY,
    user_id         UUID        NOT NULL REFERENCES app_user(id),
    question_id     UUID        NOT NULL REFERENCES question(id),
    given_answer    TEXT        NOT NULL,
    correct         BOOLEAN     NOT NULL,
    quality         SMALLINT    NOT NULL CHECK (quality BETWEEN 0 AND 5),   -- SM-2 kalite puanı
    answered_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ============ notification modülü ============
CREATE TABLE push_subscription (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL REFERENCES app_user(id),
    endpoint    TEXT NOT NULL UNIQUE,
    p256dh      TEXT NOT NULL,
    auth        TEXT NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ============ Spring Modulith olay kaydı (outbox) ============
CREATE TABLE IF NOT EXISTS event_publication (
    id                UUID NOT NULL,
    listener_id       TEXT NOT NULL,
    event_type        TEXT NOT NULL,
    serialized_event  TEXT NOT NULL,
    publication_date  TIMESTAMP WITH TIME ZONE NOT NULL,
    completion_date   TIMESTAMP WITH TIME ZONE,
    PRIMARY KEY (id)
);
CREATE INDEX IF NOT EXISTS event_publication_serialized_event_hash_idx
    ON event_publication USING hash(serialized_event);
CREATE INDEX IF NOT EXISTS event_publication_by_completion_date_idx
    ON event_publication (completion_date);

-- ============ Başlangıç verisi: ilk alan ============
INSERT INTO field (id, slug, name) VALUES
    ('00000000-0000-0000-0000-000000000001', 'microservices', 'Mikroservis Mimarisi');

INSERT INTO topic (id, field_id, slug, name) VALUES
    ('00000000-0000-0000-0000-000000000101', '00000000-0000-0000-0000-000000000001', 'api-gateway',      'API Gateway'),
    ('00000000-0000-0000-0000-000000000102', '00000000-0000-0000-0000-000000000001', 'circuit-breaker',  'Circuit Breaker'),
    ('00000000-0000-0000-0000-000000000103', '00000000-0000-0000-0000-000000000001', 'saga',             'Saga Pattern'),
    ('00000000-0000-0000-0000-000000000104', '00000000-0000-0000-0000-000000000001', 'service-discovery','Service Discovery'),
    ('00000000-0000-0000-0000-000000000105', '00000000-0000-0000-0000-000000000001', 'event-driven',     'Olay Güdümlü Mimari'),
    ('00000000-0000-0000-0000-000000000106', '00000000-0000-0000-0000-000000000001', 'data-management',  'Servis Başına Veritabanı');
