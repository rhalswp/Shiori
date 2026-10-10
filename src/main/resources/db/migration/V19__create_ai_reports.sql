CREATE TABLE ai_reports (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    report_data JSONB NOT NULL,
    ai_comment TEXT,
    generated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_ai_reports_user ON ai_reports (user_id, generated_at DESC, id DESC);
