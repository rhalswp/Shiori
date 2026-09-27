package com.shiori.search.repository;

import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.entity.SearchIndexTask;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface SearchIndexTaskRepository
        extends JpaRepository<SearchIndexTask, Long> {

    @Modifying
    @Query(
            value = """
                    INSERT INTO search_index_tasks (
                        document_type,
                        document_id,
                        attempt_count,
                        next_attempt_at,
                        last_error,
                        created_at,
                        updated_at
                    )
                    VALUES (
                        :documentType,
                        :documentId,
                        0,
                        now(),
                        NULL,
                        now(),
                        now()
                    )
                    ON CONFLICT (document_type, document_id)
                    DO UPDATE SET
                        attempt_count = 0,
                        next_attempt_at = now(),
                        last_error = NULL,
                        updated_at = now()
                    """,
            nativeQuery = true
    )
    void enqueue(
            @Param("documentType") String documentType,
            @Param("documentId") Long documentId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select task
            from SearchIndexTask task
            where task.documentType = :documentType
              and task.documentId = :documentId
            """)
    Optional<SearchIndexTask> findForUpdate(
            @Param("documentType")
            SearchDocumentType documentType,
            @Param("documentId") Long documentId
    );

    @Query(
            value = """
                    SELECT *
                    FROM search_index_tasks
                    WHERE next_attempt_at <= :now
                    ORDER BY next_attempt_at, id
                    LIMIT 25
                    FOR UPDATE SKIP LOCKED
                    """,
            nativeQuery = true
    )
    List<SearchIndexTask> findDueForUpdate(
            @Param("now") OffsetDateTime now
    );
}