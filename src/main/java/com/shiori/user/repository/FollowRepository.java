package com.shiori.user.repository;

import com.shiori.user.entity.Follow;
import com.shiori.user.entity.FollowId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FollowRepository
        extends JpaRepository<Follow, FollowId> {

    boolean existsByFollowerIdAndFollowingId(
            Long followerId,
            Long followingId
    );

    @Modifying
    @Query(
            value = """
                    INSERT INTO follows (
                        follower_id,
                        following_id,
                        created_at
                    )
                    VALUES (
                        :followerId,
                        :followingId,
                        CURRENT_TIMESTAMP
                    )
                    ON CONFLICT (
                        follower_id,
                        following_id
                    ) DO NOTHING
                    """,
            nativeQuery = true
    )
    int insertIfAbsent(
            @Param("followerId") Long followerId,
            @Param("followingId") Long followingId
    );

    @Modifying
    @Query("""
            delete from Follow follow
            where follow.follower.id = :followerId
              and follow.following.id = :followingId
            """)
    int deleteByUserIds(
            @Param("followerId") Long followerId,
            @Param("followingId") Long followingId
    );
}