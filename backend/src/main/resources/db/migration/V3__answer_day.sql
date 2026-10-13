-- Cevabın günü, kullanıcının kendi saat dilimine göre. "Bugün cevaplandı mı?" sorusu
-- sunucunun saatine değil buna bakar.
ALTER TABLE answer ADD COLUMN answered_on DATE;
UPDATE answer SET answered_on = answered_at::date;
ALTER TABLE answer ALTER COLUMN answered_on SET NOT NULL;

-- Aynı soruya aynı gün tek cevap: çift tıklama ya da eşzamanlı istek tekrar planını iki kez ilerletemez.
-- (Eski veride tekrarlar varsa ilk cevap kalır.)
DELETE FROM answer a USING answer b
 WHERE a.user_id = b.user_id AND a.question_id = b.question_id AND a.answered_on = b.answered_on
   AND a.answered_at > b.answered_at;
ALTER TABLE answer ADD CONSTRAINT uq_answer_per_day UNIQUE (user_id, question_id, answered_on);
