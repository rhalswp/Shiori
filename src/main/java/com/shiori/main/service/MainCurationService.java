package com.shiori.main.service;

import com.shiori.book.entity.Book;
import com.shiori.main.dto.response.CuratedReviewResponse;
import com.shiori.main.dto.response.CuratedReviewsResponse;
import com.shiori.main.repository.MainCurationRepository;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MainCurationService {

    private static final PageRequest FIRST_TEN = PageRequest.of(0, 10);

    private final MainCurationRepository repository;

    public CuratedReviewsResponse getByGenre(Long genreId) {
        return toResponse(repository.findLatestByGenre(
                genreId, ReviewStatus.PUBLISHED, FIRST_TEN
        ));
    }

    public CuratedReviewsResponse getByEmotion(Long emotionId) {
        return toResponse(repository.findLatestByEmotion(
                emotionId, ReviewStatus.PUBLISHED, FIRST_TEN
        ));
    }

    private CuratedReviewsResponse toResponse(List<Review> reviews) {
        return new CuratedReviewsResponse(
                reviews.stream().map(this::toReviewResponse).toList()
        );
    }

    private CuratedReviewResponse toReviewResponse(Review review) {
        Book book = review.getBook();
        User author = review.getUser();

        String thumbnailUrl = review.getThumbnailUrl() != null
                ? review.getThumbnailUrl()
                : book.getThumbnailUrl();

        return new CuratedReviewResponse(
                review.getId(),
                review.getTitle(),
                thumbnailUrl,
                review.getRating(),
                new CuratedReviewResponse.BookSummary(
                        book.getId(), book.getTitle(), book.getAuthor()
                ),
                new CuratedReviewResponse.AuthorSummary(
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