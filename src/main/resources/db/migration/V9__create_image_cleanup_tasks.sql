CREATE TABLE image_cleanup_tasks (
                                     id BIGSERIAL PRIMARY KEY,
                                     image_url VARCHAR(500) NOT NULL,
                                     attempt_count INTEGER NOT NULL DEFAULT 0,
                                     next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT now(),
                                     last_error VARCHAR(500),
                                     created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
                                     updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
                                     CONSTRAINT ck_image_cleanup_attempt_count
                                         CHECK (attempt_count >= 0)
);

CREATE UNIQUE INDEX ux_image_cleanup_tasks_url
    ON image_cleanup_tasks (image_url);

CREATE INDEX ix_image_cleanup_tasks_pending
    ON image_cleanup_tasks (next_attempt_at, id);