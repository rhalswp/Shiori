UPDATE user_books
SET read_at = NULL
WHERE shelf_status = 'WISH'
  AND read_at IS NOT NULL;

UPDATE books
SET wish_count = 0
WHERE wish_count < 0;

ALTER TABLE user_books
DROP CONSTRAINT ck_user_books_read_at;

ALTER TABLE user_books
    ADD CONSTRAINT ck_user_books_read_at CHECK (
        (
            shelf_status = 'READ'
                AND read_at IS NOT NULL
            )
            OR
        (
            shelf_status = 'WISH'
                AND read_at IS NULL
            )
        );

ALTER TABLE books
    ADD CONSTRAINT ck_books_wish_count CHECK (
        wish_count >= 0
        );