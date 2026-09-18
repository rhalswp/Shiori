CREATE TABLE review_bookmarks (
    user_id BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    review_id BIGINT NOT NULL REFERENCES reviews (id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, review_id)
);

CREATE INDEX ix_bookmarks_user ON review_bookmarks (user_id, created_at DESC);
