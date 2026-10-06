package com.shiori.review.repository;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.user.entity.UserRole;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository
        extends JpaRepository<Review, Long> {

    /** 사용자가 같은 도서에 작성한 공개 리뷰가 있는지 확인한다. */
    boolean existsByUser_IdAndBook_IdAndStatusAndDeletedAtIsNull(
            Long userId,
            Long bookId,
            ReviewStatus status
    );

    @Query("""
            select distinct review
            from Review review
            join fetch review.book
            join fetch review.user
            left join fetch review.hashtags
            where review.status = :status
              and review.deletedAt is null
            """)
    List<Review> findSearchableReviews(
            @Param("status") ReviewStatus status
    );

    @Query("""
            select distinct review
            from Review review
            join fetch review.book
            join fetch review.user
            left join fetch review.hashtags
            where review.status = :status
              and review.deletedAt is null
              and review.user.id = :userId
            """)
    List<Review> findSearchableReviewsByUserId(
            @Param("status") ReviewStatus status,
            @Param("userId") Long userId
    );

    @Query("""
            select distinct review
            from Review review
            join fetch review.book
            join fetch review.user
            left join fetch review.hashtags
            where review.id = :reviewId
              and review.status = :status
              and review.deletedAt is null
            """)
    Optional<Review> findSearchableReviewById(
            @Param("reviewId") Long reviewId,
            @Param("status") ReviewStatus status
    );

    @Query("""
            select distinct review
            from Review review
            join fetch review.book
            join fetch review.user
            left join fetch review.hashtags
            where review.book.id = :bookId
              and review.status = :status
              and review.deletedAt is null
            """)
    List<Review> findSearchableReviewsByBookId(
            @Param("bookId") Long bookId,
            @Param("status") ReviewStatus status
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select review
            from Review review
            where review.id = :reviewId
            """)
    Optional<Review> findByIdForUpdate(
            @Param("reviewId") Long reviewId
    );

    /** 삭제되지 않은 공개 리뷰 수를 조회한다. */
    long countByBook_IdAndStatusAndDeletedAtIsNull(
            Long bookId,
            ReviewStatus status
    );

    long countByUser_IdAndStatusAndDeletedAtIsNull(
            Long userId,
            ReviewStatus status
    );

    /** 삭제되지 않은 공개 리뷰에서 감정별 선택 횟수를 조회한다. */
    @Query("""
            select
                emotion.id as emotionId,
                count(review.id) as pickedCount
            from Review review
            join review.emotions emotion
            where review.book.id = :bookId
              and review.status = :status
              and review.deletedAt is null
            group by emotion.id
            """)
    List<EmotionCount> countEmotions(
            @Param("bookId") Long bookId,
            @Param("status") ReviewStatus status
    );

    /** AI 작성자를 제외한 공개 리뷰 수를 조회한다. */
    @Query("""
        select count(review)
        from Review review
        where review.book.id = :bookId
          and review.status = :status
          and review.deletedAt is null
          and review.user.role <> :excludedRole
        """)
    long countNonAiReviews(
            @Param("bookId") Long bookId,
            @Param("status") ReviewStatus status,
            @Param("excludedRole") UserRole excludedRole
    );

    /** AI 작성자를 제외한 공개 리뷰의 감정 선택 횟수를 조회한다. */
    @Query("""
        select
            emotion.id as emotionId,
            count(review.id) as pickedCount
        from Review review
        join review.emotions emotion
        where review.book.id = :bookId
          and review.status = :status
          and review.deletedAt is null
          and review.user.role <> :excludedRole
        group by emotion.id
        """)
    List<EmotionCount> countNonAiEmotions(
            @Param("bookId") Long bookId,
            @Param("status") ReviewStatus status,
            @Param("excludedRole") UserRole excludedRole
    );

    Page<Review> findByUser_IdAndStatusAndDeletedAtIsNull(
            Long userId,
            ReviewStatus status,
            Pageable pageable
    );

    @Query(
            value = """
                select review
                from Review review
                join fetch review.book
                join fetch review.user
                where review.user.id = :userId
                  and review.status = :status
                  and review.deletedAt is null
                order by review.publishedAt desc,
                         review.id desc
                """,
            countQuery = """
                select count(review)
                from Review review
                where review.user.id = :userId
                  and review.status = :status
                  and review.deletedAt is null
                """
    )
    Page<Review> findPublishedReviewsByUserId(
            @Param("userId") Long userId,
            @Param("status") ReviewStatus status,
            Pageable pageable
    );

    @Query("""
        select distinct review
        from Review review
        join fetch review.book
        join fetch review.user
        left join fetch review.emotions
        left join fetch review.hashtags
        where review.id in :reviewIds
        """)
    List<Review> findAllWithDetailsByIdIn(
            @Param("reviewIds") List<Long> reviewIds
    );

    @Modifying
    @Query("""
            update Review review
            set review.bookmarkCount = review.bookmarkCount + 1
            where review.id = :reviewId
            """)
    int incrementBookmarkCount(
            @Param("reviewId") Long reviewId
    );

    @Modifying
    @Query("""
            update Review review
            set review.bookmarkCount = review.bookmarkCount - 1
            where review.id = :reviewId
              and review.bookmarkCount > 0
            """)
    int decrementBookmarkCount(
            @Param("reviewId") Long reviewId
    );

    @Query("""
            select review.bookmarkCount
            from Review review
            where review.id = :reviewId
            """)
    Optional<Integer> findBookmarkCount(
            @Param("reviewId") Long reviewId
    );

    @Modifying
    @Query("""
            update Review review
            set review.likeCount = review.likeCount + 1
            where review.id = :reviewId
            """)
    int incrementLikeCount(
            @Param("reviewId") Long reviewId
    );

    @Modifying
    @Query("""
            update Review review
            set review.likeCount = review.likeCount - 1
            where review.id = :reviewId
              and review.likeCount > 0
            """)
    int decrementLikeCount(
            @Param("reviewId") Long reviewId
    );

    @Query("""
            select review.likeCount
            from Review review
            where review.id = :reviewId
            """)
    Optional<Integer> findLikeCount(
            @Param("reviewId") Long reviewId
    );
    @Modifying
    @Query("""
        update Review review
        set review.commentCount = review.commentCount + 1
        where review.id = :reviewId
          and review.status = :status
          and review.deletedAt is null
        """)
    int incrementCommentCount(
            @Param("reviewId") Long reviewId,
            @Param("status") ReviewStatus status
    );

    @Modifying
    @Query("""
        update Review review
        set review.commentCount = review.commentCount - 1
        where review.id = :reviewId
          and review.status = :status
          and review.deletedAt is null
          and review.commentCount > 0
        """)
    int decrementCommentCount(
            @Param("reviewId") Long reviewId,
            @Param("status") ReviewStatus status
    );

    @Query("""
        select review.commentCount
        from Review review
        where review.id = :reviewId
          and review.status = :status
          and review.deletedAt is null
        """)
    Optional<Integer> findCommentCount(
            @Param("reviewId") Long reviewId,
            @Param("status") ReviewStatus status
    );

    @Query("""
        select distinct review
        from Review review
        join fetch review.book
        join fetch review.user
        left join fetch review.emotions
        left join fetch review.hashtags
        where review.id in :reviewIds
          and review.status = :status
          and review.deletedAt is null
          and review.user.deletedAt is null
          and review.publishedAt is not null
        """)
    List<Review> findVisibleWithDetailsByIdIn(
            @Param("reviewIds") List<Long> reviewIds,
            @Param("status") ReviewStatus status
    );

    interface EmotionCount {

        Long getEmotionId();

        long getPickedCount();
    }
}