package com.shiori.review.repository;

import com.shiori.review.entity.Hashtag;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

public interface HashtagStatsRepository
        extends Repository<Hashtag, Long> {

    /** 선택된 해시태그 사용 횟수를 DB에서 원자적으로 증가시킨다. */
    @Modifying(flushAutomatically = true)
    @Transactional
    @Query("""
            update Hashtag hashtag
            set hashtag.usageCount = hashtag.usageCount + 1
            where hashtag.id in :hashtagIds
            """)
    int incrementUsageCounts(
            @Param("hashtagIds") Set<Long> hashtagIds
    );

    /** 사용 횟수가 1 이상인 해시태그만 원자적으로 감소시킨다. */
    @Modifying(flushAutomatically = true)
    @Transactional
    @Query("""
        update Hashtag hashtag
        set hashtag.usageCount =
                hashtag.usageCount - 1
        where hashtag.id in :hashtagIds
          and hashtag.usageCount > 0
        """)
    int decrementUsageCounts(
            @Param("hashtagIds") Set<Long> hashtagIds
    );
}