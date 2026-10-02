package com.shiori.review.repository;

import com.shiori.review.entity.Hashtag;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RelatedHashtagRepository
        extends Repository<Hashtag, Long> {

    @Query(value = """
            WITH visible_reviews AS (
                SELECT r.id, r.book_id
                FROM reviews r
                JOIN users u ON u.id = r.user_id
                WHERE r.status = 'PUBLISHED'
                  AND r.deleted_at IS NULL
                  AND u.deleted_at IS NULL
                  AND r.published_at IS NOT NULL
            ),
            main_reviews AS (
                SELECT vr.id, vr.book_id
                FROM visible_reviews vr
                JOIN review_hashtags rh ON rh.review_id = vr.id
                WHERE rh.hashtag_id = :mainTagId
            ),
            candidate_counts AS (
                SELECT
                    h.id,
                    h.name,
                    COUNT(DISTINCT CASE
                        WHEN mr.id IS NOT NULL THEN vr.id
                    END) AS direct_count,
                    COUNT(DISTINCT vr.id) AS book_count
                FROM visible_reviews vr
                JOIN review_hashtags rh ON rh.review_id = vr.id
                JOIN hashtags h ON h.id = rh.hashtag_id
                LEFT JOIN main_reviews mr ON mr.id = vr.id
                WHERE h.id <> :mainTagId
                  AND EXISTS (
                      SELECT 1
                      FROM main_reviews source
                      WHERE source.book_id = vr.book_id
                  )
                GROUP BY h.id, h.name
            )
            SELECT id, name
            FROM candidate_counts
            ORDER BY
                CASE WHEN direct_count > 0 THEN 0 ELSE 1 END,
                CASE
                    WHEN direct_count > 0 THEN direct_count
                    ELSE book_count
                END DESC,
                id ASC
            LIMIT 9
            """, nativeQuery = true)
    List<RelatedTag> findRelated(
            @Param("mainTagId") Long mainTagId
    );

    interface RelatedTag {

        Long getId();

        String getName();
    }
}