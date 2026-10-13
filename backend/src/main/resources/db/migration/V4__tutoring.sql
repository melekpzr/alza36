-- ============ tutoring modülü ============

-- Üretilmiş anlatımlar, herkes için önbellek.
-- answer_key: kullanıcının normalleştirilmiş cevabı; anlatım yapılan yanlışa özel olur.
CREATE TABLE explanation (
    question_id  UUID         NOT NULL REFERENCES question(id),
    depth        VARCHAR(10)  NOT NULL,               -- SIMPLE, DEEPER
    answer_key   TEXT         NOT NULL,
    content      TEXT         NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    PRIMARY KEY (question_id, depth, answer_key)
);

-- Takip sohbeti. seq sıralamayı garanti eder (aynı milisaniyede yazılan iki mesaj).
CREATE TABLE tutor_message (
    seq          BIGSERIAL    PRIMARY KEY,
    user_id      UUID         NOT NULL REFERENCES app_user(id),
    question_id  UUID         NOT NULL REFERENCES question(id),
    role         VARCHAR(10)  NOT NULL,               -- USER, TUTOR
    content      TEXT         NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_tutor_message_thread ON tutor_message(user_id, question_id, seq);
CREATE INDEX idx_tutor_message_daily  ON tutor_message(user_id, created_at) WHERE role = 'USER';
