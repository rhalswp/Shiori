package com.shiori.review.service;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class ReviewExploreServiceTest {

    @Mock
    private ReviewExploreRepository exploreRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private ReviewLikeRepository likeRepository;

    @Mock
    private ReviewBookmarkRepository bookmarkRepository;

    @Mock
    private ReviewSummaryMapper summaryMapper;

    private ReviewCursorCodec cursorCodec;

    private ReviewExploreService service;

    private final OffsetDateTime publishedAt =
            OffsetDateTime.parse("2026-10-02T10:00:00+09:00");

    @BeforeEach
    void setUp() {
        cursorCodec = new ReviewCursorCodec(
                JsonMapper.builder().build()
        );

        service = new ReviewExploreService(
                exploreRepository,
                reviewRepository,
                likeRepository,
                bookmarkRepository,
                cursorCodec,
                summaryMapper
        );
    }

    @Test
    void returnsEmptyLastPageWhenNoCandidatesExist() {
        ReviewExploreRequest request = request(20);

        when(exploreRepository.findCandidates(request, null))
                .thenReturn(List.of());

        ReviewExploreResponse response =
                service.getReviews(request, null);

        assertThat(response.content()).isEmpty();
        assertThat(response.nextCursor()).isNull();
        assertThat(response.hasNext()).isFalse();

        verifyNoInteractions(
                reviewRepository,
                likeRepository,
                bookmarkRepository,
                summaryMapper
        );
    }

    @Test
    void preservesCandidateOrderForGuestAndReturnsNextCursor() {
        ReviewExploreRequest request = request(2);

        ReviewExploreRow firstRow = row(30L, 10);
        ReviewExploreRow secondRow = row(20L, 5);
        ReviewExploreRow extraRow = row(10L, 1);

        Review firstReview = review(30L);
        Review secondReview = review(20L);

        UserReviewSummaryResponse firstCard =
                mock(UserReviewSummaryResponse.class);
        UserReviewSummaryResponse secondCard =
                mock(UserReviewSummaryResponse.class);

        when(exploreRepository.findCandidates(request, null))
                .thenReturn(List.of(firstRow, secondRow, extraRow));

        when(reviewRepository.findVisibleWithDetailsByIdIn(
                List.of(30L, 20L),
                ReviewStatus.PUBLISHED
        )).thenReturn(List.of(secondReview, firstReview));

        when(summaryMapper.toResponse(
                firstReview,
                Set.of(),
                Set.of()
        )).thenReturn(firstCard);

        when(summaryMapper.toResponse(
                secondReview,
                Set.of(),
                Set.of()
        )).thenReturn(secondCard);

        ReviewExploreResponse response =
                service.getReviews(request, null);

        assertThat(response.content())
                .containsExactly(firstCard, secondCard);
        assertThat(response.hasNext()).isTrue();

        assertThat(cursorCodec.decode(
                response.nextCursor(),
                ReviewExploreSort.POPULAR
        )).isEqualTo(secondRow.toCursor(ReviewExploreSort.POPULAR));

        verifyNoInteractions(likeRepository, bookmarkRepository);

        verify(reviewRepository).findVisibleWithDetailsByIdIn(
                List.of(30L, 20L),
                ReviewStatus.PUBLISHED
        );
    }

    @Test
    void returnsNoCursorOnLastPage() {
        ReviewExploreRequest request = request(2);
        Review review = review(30L);

        UserReviewSummaryResponse card =
                mock(UserReviewSummaryResponse.class);

        when(exploreRepository.findCandidates(request, null))
                .thenReturn(List.of(row(30L, 10)));

        when(reviewRepository.findVisibleWithDetailsByIdIn(
                List.of(30L),
                ReviewStatus.PUBLISHED
        )).thenReturn(List.of(review));

        when(summaryMapper.toResponse(
                review,
                Set.of(),
                Set.of()
        )).thenReturn(card);

        ReviewExploreResponse response =
                service.getReviews(request, null);

        assertThat(response.content()).containsExactly(card);
        assertThat(response.nextCursor()).isNull();
        assertThat(response.hasNext()).isFalse();
    }

    private ReviewExploreRequest request(int size) {
        return new ReviewExploreRequest(
                null,
                null,
                null,
                null,
                null,
                size,
                "POPULAR"
        );
    }

    private ReviewExploreRow row(Long id, int likes) {
        return new ReviewExploreRow(id, publishedAt, likes, 0);
    }

    private Review review(Long id) {
        Review review = mock(Review.class);
        when(review.getId()).thenReturn(id);
        return review;
    }

    @Test
    void fetchesViewerReactionsInBatches() {
        ReviewExploreRequest request = request(2);
        Long viewerId = 100L;

        Review firstReview = review(30L);
        Review secondReview = review(20L);

        UserReviewSummaryResponse firstCard =
                mock(UserReviewSummaryResponse.class);
        UserReviewSummaryResponse secondCard =
                mock(UserReviewSummaryResponse.class);

        when(exploreRepository.findCandidates(request, null))
                .thenReturn(List.of(row(30L, 10), row(20L, 5)));

        when(reviewRepository.findVisibleWithDetailsByIdIn(
                List.of(30L, 20L),
                ReviewStatus.PUBLISHED
        )).thenReturn(List.of(firstReview, secondReview));

        when(likeRepository.findReviewIdsByUserIdAndReviewIdIn(
                viewerId,
                List.of(30L, 20L)
        )).thenReturn(List.of(30L));

        when(bookmarkRepository.findReviewIdsByUserIdAndReviewIdIn(
                viewerId,
                List.of(30L, 20L)
        )).thenReturn(List.of(20L));

        when(summaryMapper.toResponse(
                firstReview,
                Set.of(30L),
                Set.of(20L)
        )).thenReturn(firstCard);

        when(summaryMapper.toResponse(
                secondReview,
                Set.of(30L),
                Set.of(20L)
        )).thenReturn(secondCard);

        ReviewExploreResponse response =
                service.getReviews(request, viewerId);

        assertThat(response.content())
                .containsExactly(firstCard, secondCard);

        verify(likeRepository).findReviewIdsByUserIdAndReviewIdIn(
                viewerId,
                List.of(30L, 20L)
        );

        verify(bookmarkRepository).findReviewIdsByUserIdAndReviewIdIn(
                viewerId,
                List.of(30L, 20L)
        );
    }

    @Test
    void skipsMissingReviewAndAdvancesCursorPastScannedRows() {
        ReviewExploreRequest request = request(2);

        ReviewExploreRow visibleRow = row(30L, 10);
        ReviewExploreRow deletedRow = row(20L, 5);
        ReviewExploreRow extraRow = row(10L, 1);

        Review visibleReview = review(30L);
        UserReviewSummaryResponse card =
                mock(UserReviewSummaryResponse.class);

        when(exploreRepository.findCandidates(request, null))
                .thenReturn(List.of(visibleRow, deletedRow, extraRow));

        when(reviewRepository.findVisibleWithDetailsByIdIn(
                List.of(30L, 20L),
                ReviewStatus.PUBLISHED
        )).thenReturn(List.of(visibleReview));

        when(summaryMapper.toResponse(
                visibleReview,
                Set.of(),
                Set.of()
        )).thenReturn(card);

        ReviewExploreResponse response =
                service.getReviews(request, null);

        assertThat(response.content()).containsExactly(card);
        assertThat(response.hasNext()).isTrue();

        assertThat(cursorCodec.decode(
                response.nextCursor(),
                ReviewExploreSort.POPULAR
        )).isEqualTo(deletedRow.toCursor(ReviewExploreSort.POPULAR));
    }

    @Test
    void rejectsSizeOutsideAllowedRangeBeforeQuerying() {
        for (int size : List.of(0, 101)) {
            assertThatThrownBy(() -> service.getReviews(request(size), null))
                    .isInstanceOfSatisfying(
                            BusinessException.class,
                            exception -> assertThat(exception.getErrorCode())
                                    .isEqualTo(ErrorCode.INVALID_INPUT)
                    );
        }

        verifyNoInteractions(
                exploreRepository,
                reviewRepository,
                likeRepository,
                bookmarkRepository,
                summaryMapper
        );
    }

    @Test
    void rejectsInvalidCursorBeforeQuerying() {
        ReviewExploreRequest request = new ReviewExploreRequest(
                null,
                null,
                null,
                null,
                "invalid!",
                20,
                "POPULAR"
        );

        assertThatThrownBy(() -> service.getReviews(request, null))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        exception -> assertThat(exception.getErrorCode())
                                .isEqualTo(ErrorCode.INVALID_INPUT)
                );

        verifyNoInteractions(
                exploreRepository,
                reviewRepository,
                likeRepository,
                bookmarkRepository,
                summaryMapper
        );
    }

    @Test
    void passesDecodedCursorToRepository() {
        ReviewExploreRow lastRow = row(30L, 10);

        String encodedCursor = cursorCodec.encode(
                lastRow.toCursor(ReviewExploreSort.POPULAR)
        );

        ReviewExploreRequest request = new ReviewExploreRequest(
                null,
                null,
                null,
                null,
                encodedCursor,
                20,
                "POPULAR"
        );

        when(exploreRepository.findCandidates(
                request,
                lastRow.toCursor(ReviewExploreSort.POPULAR)
        )).thenReturn(List.of());

        ReviewExploreResponse response = service.getReviews(request, null);

        assertThat(response.content()).isEmpty();

        verify(exploreRepository).findCandidates(
                request,
                lastRow.toCursor(ReviewExploreSort.POPULAR)
        );
    }
}