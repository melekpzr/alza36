-- ============ "Bu soruda hata var" bildirimleri kişi başına tek ============
-- Bir kullanıcı aynı soruyu bir kez bildirebilir; flag_count farklı kullanıcıların sayısıdır.
-- Böylece tek kişi tekrar tekrar bildirerek bir soruyu gösterimden kaldıramaz.
CREATE TABLE question_flag (
    user_id     UUID         NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    question_id UUID         NOT NULL REFERENCES question(id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, question_id)
);
COMMENT ON TABLE question_flag IS 'Kim hangi soruyu hatalı bildirdi; question.flag_count bunun sayısıdır';
