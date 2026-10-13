-- ============ Kullanıcıların oluşturabildiği alanlar ============
ALTER TABLE field ADD COLUMN description TEXT;
ALTER TABLE field ADD COLUMN created_by UUID REFERENCES app_user(id);   -- null: uygulamayla gelen alan
ALTER TABLE field ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT now();

UPDATE field SET description = 'Servisleri bağımsız geliştirip ölçeklemenin desenleri: gateway, saga, circuit breaker ve diğerleri.'
 WHERE slug = 'microservices';
UPDATE field SET description = 'Çocukların bilişsel, dil, sosyal-duygusal ve motor gelişimini açıklayan temel kuramlar.'
 WHERE slug = 'cocuk-gelisimi';

-- AI'ın bir alan isteği için önerisi. Kabul edilirken kullanıcıdan gelen metin değil bu kayıt kullanılır.
CREATE TABLE field_proposal (
    id                 UUID PRIMARY KEY,
    user_id            UUID         NOT NULL REFERENCES app_user(id),
    request            TEXT         NOT NULL,
    verdict            VARCHAR(10)  NOT NULL,              -- NEW, EXISTING, REJECTED
    name               TEXT,
    slug               TEXT,
    description        TEXT,
    topics             JSONB,
    existing_field_id  UUID REFERENCES field(id),
    reason             TEXT,
    accepted_field_id  UUID REFERENCES field(id),
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_field_proposal_daily ON field_proposal(user_id, created_at);

-- ============ Alan başına kullanıcı ayarları ============
CREATE TABLE field_subscription (
    user_id                UUID      NOT NULL REFERENCES app_user(id),
    field_id               UUID      NOT NULL REFERENCES field(id),
    notify_at              TIME      NOT NULL DEFAULT '08:00',
    notifications_enabled  BOOLEAN   NOT NULL DEFAULT true,
    daily_size             SMALLINT  NOT NULL DEFAULT 5 CHECK (daily_size BETWEEN 1 AND 20),
    PRIMARY KEY (user_id, field_id)
);

-- Mevcut konu seçimlerinden alan ayarlarını oluştur (kullanıcının genel bildirim saatiyle)
INSERT INTO field_subscription (user_id, field_id, notify_at)
SELECT DISTINCT ts.user_id, t.field_id, u.notify_at
  FROM topic_subscription ts
  JOIN topic t ON t.id = ts.topic_id
  JOIN app_user u ON u.id = ts.user_id;

-- ============ Günlük set alan başına ============
ALTER TABLE daily_set ADD COLUMN field_id UUID REFERENCES field(id);
UPDATE daily_set ds SET field_id = (
    SELECT t.field_id FROM daily_set_item i
      JOIN question q ON q.id = i.question_id
      JOIN topic t ON t.id = q.topic_id
     WHERE i.daily_set_id = ds.id
     LIMIT 1);
DELETE FROM daily_set WHERE field_id IS NULL;   -- yalnızca boş setler (öğesi olmayanlar)
ALTER TABLE daily_set ALTER COLUMN field_id SET NOT NULL;
ALTER TABLE daily_set DROP CONSTRAINT daily_set_user_id_set_date_key;
ALTER TABLE daily_set ADD CONSTRAINT uq_daily_set_per_field UNIQUE (user_id, field_id, set_date);

-- app_user.notify_at artık yalnızca yeni alanlar için varsayılan bildirim saati
COMMENT ON COLUMN app_user.notify_at IS 'Yeni seçilen alanlar için varsayılan bildirim saati';
