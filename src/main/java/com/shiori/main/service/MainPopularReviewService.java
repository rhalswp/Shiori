package com.shiori.main.service;

import com.shiori.book.entity.Book;
import com.shiori.main.dto.response.PopularReviewResponse;
import com.shiori.main.dto.response.PopularReviewsResponse;
import com.shiori.main.repository.MainPopularReviewRepository;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MainPopularReviewService {

    private static final int MAX_RESULTS = 10;

    private final MainPopularReviewRepository repository;

    public List<Review> getPopularReviews() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        List<Long> candidates = repository.findTopCandidates(
                now.minusDays(7),
                now
        );

        if (candidates.isEmpty()) {
            return List.of();
        }

        List<Long> shuffled = new ArrayList<>(candidates);
        Collections.shuffle(shuffled);
        List<Long> selectedIds = shuffled.subList(
                0,
                Math.min(MAX_RESULTS, shuffled.size())
        );

        Map<Long, Review> reviewsById = repository
                .findByIdInAndStatusAndDeletedAtIsNull(
                        selectedIds,
                        ReviewStatus.PUBLISHED
                )
                .stream()
                .collect(Collectors.toMap(Review::getId, Function.identity()));

        return selectedIds.stream()
                .map(reviewsById::get)
                .filter(Objects::nonNull)
                .toList();
    }

    public PopularReviewsResponse getPopularReviewsResponse() {
        List<PopularReviewResponse> reviews = getPopularReviews().stream()
                .map(this::toResponse)
                .toList();

        return new PopularReviewsResponse(reviews);
    }

    private PopularReviewResponse toResponse(Review review) {
        Book book = review.getBook();
        User author = review.getUser();

        String thumbnailUrl = review.getThumbnailUrl() != null
                ? review.getThumbnailUrl()
                : book.getThumbnailUrl();

        return new PopularReviewResponse(
                review.getId(),
                review.getTitle(),
                thumbnailUrl,
                review.getRating(),
                new PopularReviewResponse.BookSummary(
                        book.getId(),
                        book.getTitle(),
                        book.getAuthor()
                ),
                new PopularReviewResponse.AuthorSummary(
                        author.getId(),
                        author.getNickname(),
                        author.getProfileImageUrl()
                ),
                review.getLikeCount(),
                review.getCommentCount(),
                review.getBookmarkCount(),
                review.getPublishedAt()
        );
    }
}
