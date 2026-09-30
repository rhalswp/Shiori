CREATE TABLE user_recommendations (
                                      id BIGSERIAL PRIMARY KEY,
                                      user_id BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                                      book_id BIGINT NOT NULL REFERENCES books (id) ON DELETE CASCADE,
                                      score NUMERIC(6, 4) NOT NULL,
                                      reason VARCHAR(200),
                                      strategy VARCHAR(20) NOT NULL,
                                      generated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
                                      expires_at TIMESTAMPTZ NOT NULL DEFAULT (now() + INTERVAL '7 days'),

                                      CONSTRAINT ck_user_recommendations_strategy
                                          CHECK (strategy IN ('PERSONAL', 'PREFERENCE', 'POPULAR'))
);

CREATE UNIQUE INDEX ux_user_recommend
    ON user_recommendations (user_id, book_id);

CREATE INDEX ix_user_recommend_list
    ON user_recommendations (user_id, score DESC);