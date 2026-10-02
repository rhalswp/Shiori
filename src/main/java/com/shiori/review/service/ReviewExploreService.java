package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.ReviewCursor;
import com.shiori.review.dto.request.ReviewExploreRequest;
import com.shiori.review.dto.request.ReviewExploreSort;
import com.shiori.review.dto.response.ReviewExploreResponse;
import com.shiori.review.dto.response.UserReviewSummaryResponse;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewBookmarkRepository;
import com.shiori.review.repository.ReviewExploreRepository;
import com.shiori.review.repository.ReviewExploreRow;
import com.shiori.review.repository.ReviewLikeRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.review.support.ReviewCursorCodec;
import com.shiori.review.support.ReviewSummaryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewExploreService {

    private final ReviewExploreRepository exploreRepository;
    private final ReviewRepository reviewRepository;
    private final ReviewLikeRepository likeRepository;
    private final ReviewBookmarkRepository bookmarkRepository;
    private final ReviewCursorCodec cursorCodec;
    private final ReviewSummaryMapper summaryMapper;

    public ReviewExploreResponse getReviews(
            ReviewExploreRequest request,
            Long viewerId
    ) {
        int size = request.resolvedSize();

        if (size < 1 || size > 100) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        ReviewExploreSort sort = request.resolvedSort();
        ReviewCursor cursor = cursorCodec.decode(request.cursor(), sort);

        List<ReviewExploreRow> candidates =
                exploreRepository.findCandidates(request, cursor);

        if (candidates.isEmpty()) {
            return new ReviewExploreResponse(List.of(), null, false);
        }

        boolean hasNext = candidates.size() > size;

        List<ReviewExploreRow> pageRows = candidates.stream()
                .limit(size)
                .toList();

        List<Long> reviewIds = pageRows.stream()
                .map(ReviewExploreRow::reviewId)
                .toList();

        Map<Long, Review> reviewsById = reviewRepository
                .findVisibleWithDetailsByIdIn(
                        reviewIds,
                        ReviewStatus.PUBLISHED
                )
                .stream()
                .collect(Collectors.toMap(
                        Review::getId,
                        Function.identity()
                ));

        List<Review> visibleReviews = reviewIds.stream()
                .map(reviewsById::get)
                .filter(Objects::nonNull)
                .toList();

        List<Long> visibleIds = visibleReviews.stream()
                .map(Review::getId)
                .toList();

        Set<Long> likedIds = findLikedIds(viewerId, visibleIds);
        Set<Long> bookmarkedIds = findBookmarkedIds(viewerId, visibleIds);

        List<UserReviewSummaryResponse> content = visibleReviews.stream()
                .map(review -> summaryMapper.toResponse(
                        review,
                        likedIds,
                        bookmarkedIds
                ))
                .toList();

        String nextCursor = hasNext
                ? cursorCodec.encode(pageRows.getLast().toCursor(sort))
                : null;

        return new ReviewExploreResponse(content, nextCursor, hasNext);
    }

    private Set<Long> findLikedIds(
            Long viewerId,
            List<Long> reviewIds
    ) {
        if (viewerId == null || reviewIds.isEmpty()) {
            return Set.of();
        }

        return Set.copyOf(
                likeRepository.findReviewIdsByUserIdAndReviewIdIn(
                        viewerId,
                        reviewIds
                )
        );
    }

    private Set<Long> findBookmarkedIds(
            Long viewerId,
            List<Long> reviewIds
    ) {
        if (viewerId == null || reviewIds.isEmpty()) {
            return Set.of();
        }

        return Set.copyOf(
                bookmarkRepository.findReviewIdsByUserIdAndReviewIdIn(
                        viewerId,
                        reviewIds
                )
        );
    }
}