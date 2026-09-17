CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE TABLE books (
    id BIGSERIAL PRIMARY KEY,
    isbn VARCHAR(20) NOT NULL,
    title VARCHAR(500) NOT NULL,
    author VARCHAR(300),
    publisher VARCHAR(200),
    thumbnail_url VARCHAR(500),
    contents TEXT,
    published_at DATE,
    genre_id BIGINT NOT NULL REFERENCES genres (id),
    review_count INTEGER NOT NULL DEFAULT 0,
    rating_sum INTEGER NOT NULL DEFAULT 0,
    rating_count INTEGER NOT NULL DEFAULT 0,
    view_count INTEGER NOT NULL DEFAULT 0,
    ai_analysis_status VARCHAR(12) NOT NULL DEFAULT 'PENDING',
    ai_retry_count SMALLINT NOT NULL DEFAULT 0,
    ai_fail_reason VARCHAR(200),
    wish_count INTEGER NOT NULL DEFAULT 0,
    read_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    toc TEXT,
    author_intro TEXT,
    CONSTRAINT ck_books_ai_analysis_status CHECK (
        ai_analysis_status IN ('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED')
    )
);

CREATE UNIQUE INDEX ux_books_isbn ON books (isbn);
CREATE INDEX ix_books_title_trgm ON books USING GIN (title gin_trgm_ops);
CREATE INDEX ix_books_author_trgm ON books USING GIN (author gin_trgm_ops);
CREATE INDEX ix_books_genre_review ON books (genre_id, review_count DESC);
CREATE INDEX ix_books_view ON books (view_count DESC);
CREATE INDEX ix_books_ai_pending ON books (id)
    WHERE ai_analysis_status = 'PENDING';

CREATE TABLE user_books (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    book_id BIGINT NOT NULL REFERENCES books (id),
    shelf_status VARCHAR(10) NOT NULL,
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_user_books_shelf_status CHECK (shelf_status IN ('WISH', 'READ')),
    CONSTRAINT ck_user_books_read_at CHECK (
        shelf_status <> 'READ' OR read_at IS NOT NULL
    )
);

CREATE UNIQUE INDEX ux_user_books ON user_books (user_id, book_id);
CREATE INDEX ix_user_books_read ON user_books (user_id, read_at DESC)
    WHERE shelf_status = 'READ';

CREATE TABLE book_emotions (
    book_id BIGINT NOT NULL REFERENCES books (id) ON DELETE CASCADE,
    emotion_id BIGINT NOT NULL REFERENCES emotions (id),
    ai_score NUMERIC(4, 3),
    review_ratio NUMERIC(4, 3) NOT NULL DEFAULT 0,
    merged_score NUMERIC(4, 3) NOT NULL DEFAULT 0,
    review_sample INTEGER NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (book_id, emotion_id),
    CONSTRAINT ck_book_emotions_ai_score CHECK (
        ai_score IS NULL OR ai_score BETWEEN 0 AND 1
    ),
    CONSTRAINT ck_book_emotions_review_ratio CHECK (review_ratio BETWEEN 0 AND 1),
    CONSTRAINT ck_book_emotions_merged_score CHECK (merged_score BETWEEN 0 AND 1)
);

CREATE INDEX ix_book_emotions_emotion
    ON book_emotions (emotion_id, merged_score DESC);

CREATE TABLE reviews (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users (id),
    book_id BIGINT REFERENCES books (id),
    title VARCHAR(200),
    content TEXT,
    rating SMALLINT,
    thumbnail_url VARCHAR(500),
    status VARCHAR(10) NOT NULL DEFAULT 'DRAFT',
    like_count INTEGER NOT NULL DEFAULT 0,
    comment_count INTEGER NOT NULL DEFAULT 0,
    bookmark_count INTEGER NOT NULL DEFAULT 0,
    view_count INTEGER NOT NULL DEFAULT 0,
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ,
    CONSTRAINT ck_reviews_rating CHECK (rating IS NULL OR rating BETWEEN 1 AND 10),
    CONSTRAINT ck_reviews_status CHECK (status IN ('DRAFT', 'PUBLISHED')),
    CONSTRAINT ck_reviews_published_fields CHECK (
        status <> 'PUBLISHED'
        OR (
            title IS NOT NULL
            AND content IS NOT NULL
            AND book_id IS NOT NULL
            AND rating IS NOT NULL
            AND published_at IS NOT NULL
        )
    )
);

CREATE UNIQUE INDEX ux_review_user_book ON reviews (user_id, book_id)
    WHERE status = 'PUBLISHED' AND deleted_at IS NULL;
CREATE INDEX ix_reviews_published ON reviews (published_at DESC)
    WHERE status = 'PUBLISHED' AND deleted_at IS NULL;
CREATE INDEX ix_reviews_user ON reviews (user_id, published_at DESC);
CREATE INDEX ix_reviews_book ON reviews (book_id, published_at DESC);
CREATE INDEX ix_reviews_title_trgm ON reviews USING GIN (title gin_trgm_ops);
CREATE INDEX ix_reviews_popular ON reviews (like_count DESC, published_at DESC);

CREATE TABLE review_images (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users (id),
    review_id BIGINT REFERENCES reviews (id) ON DELETE CASCADE,
    image_url VARCHAR(500) NOT NULL,
    is_thumbnail BOOLEAN NOT NULL DEFAULT false,
    display_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_review_thumbnail ON review_images (review_id)
    WHERE review_id IS NOT NULL AND is_thumbnail = true;

CREATE TABLE review_emotions (
    review_id BIGINT NOT NULL REFERENCES reviews (id) ON DELETE CASCADE,
    emotion_id BIGINT NOT NULL REFERENCES emotions (id),
    PRIMARY KEY (review_id, emotion_id)
);

CREATE INDEX ix_review_emotions_emotion ON review_emotions (emotion_id);

CREATE TABLE hashtags (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    usage_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_hashtags_name ON hashtags (name);
CREATE INDEX ix_hashtags_name_trgm ON hashtags USING GIN (name gin_trgm_ops);
CREATE INDEX ix_hashtags_usage ON hashtags (usage_count DESC);

CREATE TABLE review_hashtags (
    review_id BIGINT NOT NULL REFERENCES reviews (id) ON DELETE CASCADE,
    hashtag_id BIGINT NOT NULL REFERENCES hashtags (id),
    PRIMARY KEY (review_id, hashtag_id)
);

CREATE INDEX ix_review_hashtags_tag ON review_hashtags (hashtag_id);
