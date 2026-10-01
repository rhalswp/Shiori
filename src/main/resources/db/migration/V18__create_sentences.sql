CREATE TABLE sentences (
                           id BIGSERIAL PRIMARY KEY,
                           user_id BIGINT NOT NULL,
                           book_id BIGINT NOT NULL,
                           content VARCHAR(50) NOT NULL,
                           created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
                           deleted_at TIMESTAMPTZ,

                           CONSTRAINT fk_sentences_user
                               FOREIGN KEY (user_id)
                                   REFERENCES users (id)
                                   ON DELETE CASCADE,

                           CONSTRAINT fk_sentences_book
                               FOREIGN KEY (book_id)
                                   REFERENCES books (id),

                           CONSTRAINT ck_sentences_content
                               CHECK (char_length(btrim(content)) BETWEEN 1 AND 50)
);

CREATE INDEX ix_sentences_book
    ON sentences (book_id, created_at DESC)
    WHERE deleted_at IS NULL;

CREATE INDEX ix_sentences_user
    ON sentences (user_id, created_at DESC)
    WHERE deleted_at IS NULL;