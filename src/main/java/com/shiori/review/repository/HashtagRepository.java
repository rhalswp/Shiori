package com.shiori.review.repository;

import com.shiori.review.entity.Hashtag;
import com.shiori.review.entity.ReviewStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface HashtagRepository
        extends JpaRepository<Hashtag, Long> {

    Optional<Hashtag> findByName(String name);

    List<Hashtag> findAllByNameIn(Set<String> names);

    @Query("""
            select
                hashtag.id as id,
                hashtag.name as name,
                count(review.id) as usageCount
            from Review review
            join review.hashtags hashtag
            where review.book.id = :bookId
              and review.status = :status
              and review.deletedAt is null
            group by hashtag.id, hashtag.name
            order by count(review.id) desc, hashtag.id asc
            """)
    List<PopularHashtagCount> findPopularByBookId(
            @Param("bookId") Long bookId,
            @Param("status") ReviewStatus status,
            Pageable pageable
    );

    @Modifying
    @Query(
            value = """
                    INSERT INTO hashtags (
                        name,
                        usage_count,
                        created_at
                    )
                    VALUES (
                        :name,
                        0,
                        now()
                    )
                    ON CONFLICT (name)
                    DO NOTHING
                    """,
            nativeQuery = true
    )
    int insertIfAbsent(
            @Param("name") String name
    );

    interface PopularHashtagCount {

        Long getId();

        String getName();

        long getUsageCount();
    }
}