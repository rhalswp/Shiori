CREATE INDEX ix_review_images_unattached_created
    ON review_images (created_at, id)
    WHERE review_id IS NULL;