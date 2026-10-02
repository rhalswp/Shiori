package com.shiori.user.repository;

import com.shiori.user.entity.Follow;
import com.shiori.user.entity.FollowId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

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

    @Query(
            value = """
                select follow
                from Follow follow
                join fetch follow.follower follower
                where follow.following.id = :userId
                  and follower.deletedAt is null
                order by follow.createdAt desc,
                         follower.id desc
                """,
            countQuery = """
                select count(follow)
                from Follow follow
                where follow.following.id = :userId
                  and follow.follower.deletedAt is null
                """
    )
    Page<Follow> findFollowers(
            @Param("userId") Long userId,
            Pageable pageable
    );

    @Query(
            value = """
                select follow
                from Follow follow
                join fetch follow.following following
                where follow.follower.id = :userId
                  and following.deletedAt is null
                order by follow.createdAt desc,
                         following.id desc
                """,
            countQuery = """
                select count(follow)
                from Follow follow
                where follow.follower.id = :userId
                  and follow.following.deletedAt is null
                """
    )
    Page<Follow> findFollowings(
            @Param("userId") Long userId,
            Pageable pageable
    );

    @Query("""
        select follow.following.id
        from Follow follow
        where follow.follower.id = :followerId
          and follow.following.id in :followingIds
        """)
    List<Long> findFollowingIds(
            @Param("followerId") Long followerId,
            @Param("followingIds") List<Long> followingIds
    );

    /** 새 리뷰 알림을 받을 활성 팔로워 ID를 조회한다. */
    @Query("""
            select follow.follower.id
            from Follow follow
            where follow.following.id = :userId
              and follow.follower.deletedAt is null
            """)
    List<Long> findActiveFollowerIds(
            @Param("userId") Long userId
    );
}