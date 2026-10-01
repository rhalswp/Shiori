package com.shiori.review.repository;

import com.shiori.review.entity.Comment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CommentRepository
        extends JpaRepository<Comment, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select comment
            from Comment comment
            join fetch comment.user
            left join fetch comment.parent
            where comment.id = :commentId
              and comment.deletedAt is null
            """)
    Optional<Comment> findByIdForUpdate(
            @Param("commentId") Long commentId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select comment
            from Comment comment
            join fetch comment.user
            where comment.id = :commentId
            """)
    Optional<Comment> findAnyByIdForUpdate(
            @Param("commentId") Long commentId
    );

    @Query("""
        select comment.review.id
        from Comment comment
        where comment.id = ?1
        """)
    Optional<Long> findReviewIdById(Long commentId);

    @Query("""
            select distinct comment
            from Comment comment
            join fetch comment.user
            left join fetch comment.replyToUser
            left join fetch comment.parent
            where comment.review.id = :reviewId
            order by comment.createdAt asc,
                     comment.id asc
            """)
    List<Comment> findAllByReviewId(
            @Param("reviewId") Long reviewId
    );
}