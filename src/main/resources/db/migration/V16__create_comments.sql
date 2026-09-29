CREATE TABLE comments (
    id BIGSERIAL PRIMARY KEY,

    review_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    reply_to_user_id BIGINT,
    parent_id BIGINT,

    content VARCHAR(1000) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ,

    CONSTRAINT fk_comments_review
        FOREIGN KEY (review_id)
            REFERENCES reviews (id)
            ON DELETE CASCADE,

    CONSTRAINT fk_comments_user
        FOREIGN KEY (user_id)
            REFERENCES users (id),

    CONSTRAINT fk_comments_reply_to_user
        FOREIGN KEY (reply_to_user_id)
            REFERENCES users (id),

    CONSTRAINT fk_comments_parent
        FOREIGN KEY (parent_id)
            REFERENCES comments (id),

    CONSTRAINT ck_comments_content
        CHECK (length(btrim(content)) BETWEEN 1 AND 1000)
);

CREATE INDEX ix_comments_review
    ON comments (review_id, created_at);

CREATE INDEX ix_comments_parent
    ON comments (parent_id);