package com.shiori.search.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.book.repository.BookEmotionRepository;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.search.document.ReviewSearchDocument;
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
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchIndexReviewAuthorTest {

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
    private Review review;

    @Mock
    private Book book;

    @Mock
    private User user;

    @Mock
    private HashtagRepository hashtagRepository;

    private SearchIndexService service;

    @BeforeEach
    void setUp() {
        service = new SearchIndexService(
                operations,
                bookRepository,
                reviewRepository,
                userRepository,
                bookEmotionRepository,
                hashtagRepository
        );
    }

    @Test
    void updatesReviewAuthorAfterNicknameChange() {
        prepareSearchableReview();
        when(user.getNickname()).thenReturn("새닉네임");

        service.syncReviewAuthors(48L);

        ReviewSearchDocument document = savedReviewDocument();
        assertEquals("새닉네임", document.getNickname());
        assertEquals("새닉네임", document.getNicknameExact());
    }

    @Test
    void masksReviewAuthorAfterWithdrawal() {
        prepareSearchableReview();
        when(user.getDeletedAt()).thenReturn(OffsetDateTime.now());

        service.syncReviewAuthors(48L);

        ReviewSearchDocument document = savedReviewDocument();
        assertEquals("탈퇴한 사용자", document.getNickname());
        assertEquals("탈퇴한 사용자", document.getNicknameExact());
        verify(user, never()).getNickname();
    }

    private void prepareSearchableReview() {
        when(reviewRepository.findSearchableReviewsByUserId(
                ReviewStatus.PUBLISHED,
                48L
        )).thenReturn(List.of(review));

        when(review.getId()).thenReturn(17L);
        when(review.getTitle()).thenReturn("데미안 리뷰");
        when(review.getBook()).thenReturn(book);
        when(review.getUser()).thenReturn(user);
        when(review.getHashtags()).thenReturn(Set.of());

        when(book.getId()).thenReturn(21L);
        when(book.getTitle()).thenReturn("데미안");
    }

    private ReviewSearchDocument savedReviewDocument() {
        ArgumentCaptor<ReviewSearchDocument> captor =
                ArgumentCaptor.forClass(ReviewSearchDocument.class);

        verify(operations).save(captor.capture());
        return captor.getValue();
    }
}