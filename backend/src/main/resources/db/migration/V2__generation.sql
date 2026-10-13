-- Aynı konu için üretim işi tekrar tekrar kuyruğa girmesin diye "kilit" zamanı
ALTER TABLE topic ADD COLUMN last_generation_requested_at TIMESTAMPTZ;

-- Doğrulamadan geçemeyen sorunun nedeni (prompt'ları iyileştirmek için incelenir)
ALTER TABLE question ADD COLUMN review_note TEXT;

-- Takılı kalmış taslakları bulmak için
CREATE INDEX idx_question_status_created ON question(status, created_at);
