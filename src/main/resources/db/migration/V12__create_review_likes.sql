CREATE TABLE review_likes
(
    user_id    BIGINT      NOT NULL,
    review_id  BIGINT      NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_review_likes
        PRIMARY KEY (user_id, review_id),

    CONSTRAINT fk_review_likes_user
        FOREIGN KEY (user_id)
            REFERENCES users (id)
            ON DELETE CASCADE,

    CONSTRAINT fk_review_likes_review
        FOREIGN KEY (review_id)
            REFERENCES reviews (id)
            ON DELETE CASCADE
);

CREATE INDEX ix_review_likes_review
    ON review_likes (review_id, created_at DESC);