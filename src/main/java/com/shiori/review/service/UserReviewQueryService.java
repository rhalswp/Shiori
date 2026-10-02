package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.response.UserReviewListResponse;
import com.shiori.review.dto.response.UserReviewSummaryResponse;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewBookmarkRepository;
import com.shiori.review.repository.ReviewLikeRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.review.support.ReviewSummaryMapper;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserReviewQueryService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final ReviewLikeRepository likeRepository;
    private final ReviewBookmarkRepository bookmarkRepository;
    private final ReviewSummaryMapper reviewSummaryMapper;

    @Transactional(readOnly = true)
    public UserReviewListResponse getReviews(
            Long userId,
            Long viewerId,
            int page,
            int size
    ) {
        validatePage(page, size);

        userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );

        Page<Review> reviewPage =
                reviewRepository.findPublishedReviewsByUserId(
                        userId,
                        ReviewStatus.PUBLISHED,
                        PageRequest.of(page, size)
                );

        List<Long> reviewIds = reviewPage.getContent()
                .stream()
                .map(Review::getId)
                .toList();

        if (reviewIds.isEmpty()) {
            return emptyResponse(reviewPage);
        }

        Map<Long, Review> reviewsById =
                reviewRepository.findAllWithDetailsByIdIn(reviewIds)
                        .stream()
                        .collect(
                                Collectors.toMap(
                                        Review::getId,
                                        Function.identity()
                                )
                        );

        Set<Long> likedReviewIds =
                findLikedReviewIds(viewerId, reviewIds);

        Set<Long> bookmarkedReviewIds =
                findBookmarkedReviewIds(viewerId, reviewIds);

        List<UserReviewSummaryResponse> content =
                reviewIds.stream()
                        .map(reviewsById::get)
                        .map(review -> reviewSummaryMapper.toResponse(
                                review,
                                likedReviewIds,
                                bookmarkedReviewIds
                        ))
                        .toList();

        return new UserReviewListResponse(
                content,
                reviewPage.getNumber(),
                reviewPage.getSize(),
                reviewPage.getTotalElements(),
                reviewPage.getTotalPages(),
                reviewPage.isFirst(),
                reviewPage.isLast()
        );
    }

    private Set<Long> findLikedReviewIds(
            Long viewerId,
            List<Long> reviewIds
    ) {
        if (viewerId == null) {
            return Set.of();
        }

        return Set.copyOf(
                likeRepository.findReviewIdsByUserIdAndReviewIdIn(
                        viewerId,
                        reviewIds
                )
        );
    }

    private Set<Long> findBookmarkedReviewIds(
            Long viewerId,
            List<Long> reviewIds
    ) {
        if (viewerId == null) {
            return Set.of();
        }

        return Set.copyOf(
                bookmarkRepository.findReviewIdsByUserIdAndReviewIdIn(
                        viewerId,
                        reviewIds
                )
        );
    }

    private UserReviewListResponse emptyResponse(
            Page<Review> reviewPage
    ) {
        return new UserReviewListResponse(
                List.of(),
                reviewPage.getNumber(),
                reviewPage.getSize(),
                reviewPage.getTotalElements(),
                reviewPage.getTotalPages(),
                reviewPage.isFirst(),
                reviewPage.isLast()
        );
    }

    private void validatePage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT
            );
        }
    }
}