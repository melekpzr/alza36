-- Requests to replace a topic with another subject, accepted or not. They count towards the daily allowance and
-- keep a history. No foreign key to topic or field: those may be deleted later, the history stays.
CREATE TABLE topic_change (
    id          UUID PRIMARY KEY,
    user_id     UUID         NOT NULL REFERENCES app_user(id),
    topic_id    UUID         NOT NULL,
    old_name    TEXT         NOT NULL,
    request     TEXT         NOT NULL,
    verdict     VARCHAR(10)  NOT NULL,
    new_name    TEXT,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_topic_change_daily ON topic_change(user_id, created_at);
