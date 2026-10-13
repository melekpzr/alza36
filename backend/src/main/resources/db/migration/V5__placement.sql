-- Seviye testi yapıldı mı? Yeni seçilen konular false başlar; test sonrası true olur.
ALTER TABLE topic_subscription ADD COLUMN placed BOOLEAN NOT NULL DEFAULT false;
UPDATE topic_subscription SET placed = true;  -- mevcut abonelikler elle seviyelendirilmişti

-- İkinci alan: uygulama yalnızca yazılımcılar için değil. Soruları AI üretir.
INSERT INTO field (id, slug, name) VALUES
    ('00000000-0000-0000-0000-000000000002', 'cocuk-gelisimi', 'Çocuk Gelişimi');

INSERT INTO topic (id, field_id, slug, name) VALUES
    ('00000000-0000-0000-0000-000000000201', '00000000-0000-0000-0000-000000000002', 'bilissel-gelisim',      'Bilişsel Gelişim (Piaget)'),
    ('00000000-0000-0000-0000-000000000202', '00000000-0000-0000-0000-000000000002', 'dil-gelisimi',          'Dil Gelişimi'),
    ('00000000-0000-0000-0000-000000000203', '00000000-0000-0000-0000-000000000002', 'sosyal-duygusal',       'Sosyal-Duygusal Gelişim'),
    ('00000000-0000-0000-0000-000000000204', '00000000-0000-0000-0000-000000000002', 'motor-gelisim',         'Motor Gelişim'),
    ('00000000-0000-0000-0000-000000000205', '00000000-0000-0000-0000-000000000002', 'baglanma',              'Bağlanma Kuramı'),
    ('00000000-0000-0000-0000-000000000206', '00000000-0000-0000-0000-000000000002', 'yakinsal-gelisim',      'Yakınsal Gelişim Alanı (Vygotsky)');
