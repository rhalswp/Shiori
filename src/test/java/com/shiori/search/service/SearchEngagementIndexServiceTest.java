package com.shiori.search.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookEmotionRepository;
import com.shiori.book.repository.BookRepository;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.search.document.ReviewSearchDocument;
import com.shiori.search.document.UserSearchDocument;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import com.shiori.review.repository.HashtagRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchEngagementIndexServiceTest {

    private static final Long REVIEW_ID = 10L;
    private static final Long USER_ID = 20L;

    @Mock
    private ElasticsearchOperations operations;

    @Mock
    private BookRepository bookRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private BookEmotionRepository bookEmotionRepository;

    @Mock
    private HashtagRepository hashtagRepository;

    private SearchIndexService searchIndexService;

    @BeforeEach
    void setUp() {
        searchIndexService = new SearchIndexService(
                operations,
                bookRepository,
                reviewRepository,
                userRepository,
                bookEmotionRepository,
                hashtagRepository
        );
    }

    @Test
    void indexesLatestReviewLikeCount() {
        Review review = mock(Review.class);
        Book book = mock(Book.class);
        User author = mock(User.class);

        when(reviewRepository.findSearchableReviewById(
                REVIEW_ID,
                ReviewStatus.PUBLISHED
        )).thenReturn(Optional.of(review));

        when(review.getId()).thenReturn(REVIEW_ID);
        when(review.getTitle()).thenReturn("좋아요 색인 테스트");
        when(review.getBook()).thenReturn(book);
        when(review.getUser()).thenReturn(author);
        when(review.getEmotions()).thenReturn(Set.of());
        when(review.getHashtags()).thenReturn(Set.of());
        when(review.getPublishedAt())
                .thenReturn(OffsetDateTime.now());
        when(review.getLikeCount()).thenReturn(7);
        when(review.getViewCount()).thenReturn(3);

        when(book.getId()).thenReturn(30L);
        when(book.getTitle()).thenReturn("테스트 도서");
        when(book.getAuthor()).thenReturn("테스트 작가");
        when(book.getPublisher()).thenReturn("테스트 출판사");
        when(book.getThumbnailUrl()).thenReturn("book.jpg");
        when(book.getGenre()).thenReturn(null);

        when(author.getDeletedAt()).thenReturn(null);
        when(author.getNickname()).thenReturn("reviewer");

        searchIndexService.syncReview(REVIEW_ID);

        ArgumentCaptor<ReviewSearchDocument> captor =
                ArgumentCaptor.forClass(
                        ReviewSearchDocument.class
                );

        verify(operations).save(captor.capture());

        ReviewSearchDocument document = captor.getValue();

        assertEquals(REVIEW_ID, document.getId());
        assertEquals(7, document.getLikeCount());
    }

    @Test
    void indexesLatestUserFollowerCount() {
        User user = mock(User.class);

        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(user));

        when(reviewRepository.findSearchableReviewsByUserId(
                ReviewStatus.PUBLISHED,
                USER_ID
        )).thenReturn(List.of());

        when(user.getId()).thenReturn(USER_ID);
        when(user.getNickname()).thenReturn("reader");
        when(user.getProfileImageUrl()).thenReturn("profile.jpg");
        when(user.getFollowerCount()).thenReturn(12);

        searchIndexService.syncUser(USER_ID);

        ArgumentCaptor<UserSearchDocument> captor =
                ArgumentCaptor.forClass(
                        UserSearchDocument.class
                );

        verify(operations).save(captor.capture());

        UserSearchDocument document = captor.getValue();

        assertEquals(USER_ID, document.getId());
        assertEquals(12, document.getFollowerCount());
    }
}