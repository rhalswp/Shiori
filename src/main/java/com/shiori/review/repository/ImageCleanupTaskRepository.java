package com.shiori.review.repository;

import com.shiori.review.entity.ImageCleanupTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.time.OffsetDateTime;
import java.util.List;

public interface ImageCleanupTaskRepository
        extends JpaRepository<ImageCleanupTask, Long> {

    Optional<ImageCleanupTask> findByImageUrl(
            String imageUrl
    );
    @Query(
            value = """
                SELECT *
                FROM image_cleanup_tasks
                WHERE next_attempt_at <= :now
                ORDER BY next_attempt_at, id
                LIMIT 100
                FOR UPDATE SKIP LOCKED
                """,
            nativeQuery = true
    )
    List<ImageCleanupTask> findPendingForUpdate(
            @Param("now") OffsetDateTime now
    );

    @Modifying
    @Query(
            value = """
                    INSERT INTO image_cleanup_tasks (
                        image_url,
                        attempt_count,
                        next_attempt_at,
                        last_error,
                        created_at,
                        updated_at
                    )
                    VALUES (
                        :imageUrl,
                        0,
                        now(),
                        :lastError,
                        now(),
                        now()
                    )
                    ON CONFLICT (image_url)
                    DO UPDATE SET
                        next_attempt_at = LEAST(
                            image_cleanup_tasks.next_attempt_at,
                            now()
                        ),
                        last_error = EXCLUDED.last_error,
                        updated_at = now()
                    """,
            nativeQuery = true
    )
    void enqueue(
            @Param("imageUrl") String imageUrl,
            @Param("lastError") String lastError
    );
}