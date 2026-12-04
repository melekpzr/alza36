-- ============ Google ile giriş ============
ALTER TABLE app_user ADD COLUMN google_sub VARCHAR(255) UNIQUE;   -- Google hesabının değişmeyen kimliği

-- ============ Alanlar artık kişiye özel ============
-- Her kullanıcı boş başlar ve yalnızca kendi oluşturduğu alanları görür. Uygulamayla gelen
-- alanlar (created_by boş) ve onlara bağlı her şey silinir.
CREATE TEMP TABLE builtin_question ON COMMIT DROP AS
SELECT q.id FROM question q JOIN topic t ON t.id = q.topic_id JOIN field f ON f.id = t.field_id
 WHERE f.created_by IS NULL;

DELETE FROM tutor_message   WHERE question_id IN (SELECT id FROM builtin_question);
DELETE FROM explanation     WHERE question_id IN (SELECT id FROM builtin_question);
DELETE FROM answer          WHERE question_id IN (SELECT id FROM builtin_question);
DELETE FROM review_item     WHERE question_id IN (SELECT id FROM builtin_question);
DELETE FROM daily_set_item  WHERE question_id IN (SELECT id FROM builtin_question);
DELETE FROM daily_set ds    WHERE ds.field_id IN (SELECT id FROM field WHERE created_by IS NULL);
DELETE FROM question        WHERE id IN (SELECT id FROM builtin_question);
DELETE FROM topic_subscription WHERE topic_id IN
    (SELECT t.id FROM topic t JOIN field f ON f.id = t.field_id WHERE f.created_by IS NULL);
DELETE FROM topic           WHERE field_id IN (SELECT id FROM field WHERE created_by IS NULL);
DELETE FROM field_subscription WHERE field_id IN (SELECT id FROM field WHERE created_by IS NULL);
UPDATE field_proposal SET existing_field_id = NULL
 WHERE existing_field_id IN (SELECT id FROM field WHERE created_by IS NULL);
UPDATE field_proposal SET accepted_field_id = NULL
 WHERE accepted_field_id IN (SELECT id FROM field WHERE created_by IS NULL);
DELETE FROM field           WHERE created_by IS NULL;

ALTER TABLE field ALTER COLUMN created_by SET NOT NULL;
-- Kısa ad kullanıcı başına tekil: iki kişi ayrı ayrı "Kubernetes" alanı açabilir.
ALTER TABLE field DROP CONSTRAINT field_slug_key;
ALTER TABLE field ADD CONSTRAINT uq_field_owner_slug UNIQUE (created_by, slug);
COMMENT ON COLUMN field.created_by IS 'Alanın sahibi; alanı yalnızca o görür';
