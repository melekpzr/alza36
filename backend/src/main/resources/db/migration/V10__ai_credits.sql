-- ============ AI credits ============
-- Every account is on a plan; the plan decides how many AI credits it gets per month.
ALTER TABLE app_user ADD COLUMN plan VARCHAR(32) NOT NULL DEFAULT 'free';
COMMENT ON COLUMN app_user.plan IS 'Plan of the account (e.g. free); decides the monthly AI credits';

-- One row per LLM call: what it cost and whom it was charged to. The cost is stored in US dollars, so changing
-- the price of a credit later does not rewrite history.
CREATE TABLE ai_usage (
    id            UUID          PRIMARY KEY,
    user_id       UUID          REFERENCES app_user(id),   -- null: not charged to a user
    purpose       VARCHAR(32),                             -- null: made outside a charged scope
    model         VARCHAR(100)  NOT NULL,
    input_tokens  INTEGER       NOT NULL,
    output_tokens INTEGER       NOT NULL,
    cost_usd      NUMERIC(14,8) NOT NULL,
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_ai_usage_user_month ON ai_usage(user_id, created_at);
