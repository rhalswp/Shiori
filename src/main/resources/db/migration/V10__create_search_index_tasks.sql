CREATE TABLE search_index_tasks (
                                    id BIGSERIAL PRIMARY KEY,
                                    document_type VARCHAR(10) NOT NULL,
                                    document_id BIGINT NOT NULL,
                                    attempt_count INTEGER NOT NULL DEFAULT 0,
                                    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT now(),
                                    last_error VARCHAR(500),
                                    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
                                    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
                                    CONSTRAINT ck_search_index_tasks_type
                                        CHECK (document_type IN ('BOOK', 'REVIEW', 'USER')),
                                    CONSTRAINT ck_search_index_tasks_document_id
                                        CHECK (document_id > 0),
                                    CONSTRAINT ck_search_index_tasks_attempt_count
                                        CHECK (attempt_count >= 0)
);

CREATE UNIQUE INDEX ux_search_index_tasks_document
    ON search_index_tasks (document_type, document_id);

CREATE INDEX ix_search_index_tasks_due
    ON search_index_tasks (next_attempt_at, id);