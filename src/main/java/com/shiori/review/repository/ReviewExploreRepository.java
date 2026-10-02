package com.shiori.review.repository;

import com.shiori.review.dto.request.ReviewCursor;
import com.shiori.review.dto.request.ReviewExploreRequest;
import com.shiori.review.dto.request.ReviewExploreSort;
import com.shiori.review.entity.ReviewStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewExploreRepository {

    private final EntityManager entityManager;

    public List<ReviewExploreRow> findCandidates(
            ReviewExploreRequest request,
            ReviewCursor cursor
    ) {
        ReviewExploreSort sort = request.resolvedSort();
        Map<String, Object> parameters = new LinkedHashMap<>();

        StringBuilder jpql = new StringBuilder("""
                select new com.shiori.review.repository.ReviewExploreRow(
                    review.id,
                    review.publishedAt,
                    review.likeCount,
                    review.viewCount
                )
                from Review review
                where review.status = :status
                  and review.deletedAt is null
                  and review.user.deletedAt is null
                  and review.publishedAt is not null
                """);

        parameters.put("status", ReviewStatus.PUBLISHED);

        if (request.bookId() != null) {
            jpql.append(" and review.book.id = :bookId");
            parameters.put("bookId", request.bookId());
        }

        if (hasValues(request.genreIds())) {
            jpql.append(" and review.book.genre.id in :genreIds");
            parameters.put("genreIds", request.genreIds());
        }

        if (hasValues(request.emotionIds())) {
            jpql.append("""
                     and exists (
                        select emotion.id
                        from Review emotionReview
                        join emotionReview.emotions emotion
                        where emotionReview.id = review.id
                          and emotion.id in :emotionIds
                    )
                    """);
            parameters.put("emotionIds", request.emotionIds());
        }

        if (request.hashtag() != null && !request.hashtag().isBlank()) {
            jpql.append("""
                     and exists (
                        select hashtag.id
                        from Review hashtagReview
                        join hashtagReview.hashtags hashtag
                        where hashtagReview.id = review.id
                          and hashtag.name = :hashtag
                    )
                    """);
            parameters.put("hashtag", request.hashtag().trim());
        }

        String sortField = switch (sort) {
            case LATEST -> "review.publishedAt";
            case POPULAR -> "review.likeCount";
            case VIEW -> "review.viewCount";
        };

        if (cursor != null) {
            jpql.append(" and (")
                    .append(sortField)
                    .append(" < :cursorValue or (")
                    .append(sortField)
                    .append(" = :cursorValue and review.id < :cursorId))");

            Object cursorValue = switch (sort) {
                case LATEST -> OffsetDateTime.parse(cursor.value());
                case POPULAR, VIEW -> Integer.parseInt(cursor.value());
            };

            parameters.put("cursorValue", cursorValue);
            parameters.put("cursorId", cursor.reviewId());
        }

        jpql.append(" order by ")
                .append(sortField)
                .append(" desc, review.id desc");

        TypedQuery<ReviewExploreRow> query = entityManager.createQuery(
                jpql.toString(),
                ReviewExploreRow.class
        );

        parameters.forEach((name, value) -> query.setParameter(name, value));

        return query
                .setMaxResults(Math.addExact(request.resolvedSize(), 1))
                .getResultList();
    }

    private boolean hasValues(List<Long> values) {
        return values != null && !values.isEmpty();
    }
}