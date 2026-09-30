package com.shiori.book.service;

import com.shiori.book.dto.response.BookDetailResponse;
import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookEmotion;
import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.entity.UserBook;
import com.shiori.book.repository.BookEmotionRepository;
import com.shiori.book.repository.BookRepository;
import com.shiori.book.repository.UserBookRepository;
import com.shiori.emotion.entity.Emotion;
import com.shiori.genre.entity.Genre;
import com.shiori.global.exception.BusinessException;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.HashtagRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookDetailServiceTest {

    private static final Long BOOK_ID = 10L;
    private static final Long USER_ID = 20L;

    @Mock
    private BookRepository bookRepository;

    @Mock
    private BookEmotionRepository bookEmotionRepository;

    @Mock
    private UserBookRepository userBookRepository;

    @Mock
    private HashtagRepository hashtagRepository;

    private BookDetailService bookDetailService;

    @BeforeEach
    void setUp() {
        bookDetailService = new BookDetailService(
                bookRepository,
                bookEmotionRepository,
                userBookRepository,
                hashtagRepository
        );
    }

    @Test
    void returnsBookDetailForLoggedInUser() {
        Book book = mockBook();
        UserBook userBook = mock(UserBook.class);
        BookEmotion bookEmotion = mock(BookEmotion.class);
        Emotion emotion = mock(Emotion.class);
        HashtagRepository.PopularHashtagCount hashtag =
                mock(
                        HashtagRepository
                                .PopularHashtagCount.class
                );

        when(bookRepository.findDetailById(BOOK_ID))
                .thenReturn(Optional.of(book));

        when(userBookRepository.findByUser_IdAndBook_Id(
                USER_ID,
                BOOK_ID
        )).thenReturn(Optional.of(userBook));

        when(userBook.getShelfStatus())
                .thenReturn(ShelfStatus.READ);

        when(bookEmotionRepository
                .findTop3ByBook_IdOrderByMergedScoreDescEmotion_IdAsc(
                        BOOK_ID
                ))
                .thenReturn(List.of(bookEmotion));

        when(bookEmotion.getEmotion())
                .thenReturn(emotion);
        when(bookEmotion.getMergedScore())
                .thenReturn(new BigDecimal("0.820"));
        when(emotion.getId()).thenReturn(2L);
        when(emotion.getName()).thenReturn("감동적임");

        when(hashtagRepository.findPopularByBookId(
                BOOK_ID,
                ReviewStatus.PUBLISHED,
                PageRequest.of(0, 5)
        )).thenReturn(List.of(hashtag));

        when(hashtag.getId()).thenReturn(9L);
        when(hashtag.getName()).thenReturn("인생책");
        when(hashtag.getUsageCount()).thenReturn(12L);

        BookDetailResponse result =
                bookDetailService.getDetail(
                        BOOK_ID,
                        USER_ID
                );

        assertEquals(BOOK_ID, result.id());
        assertEquals("9788954699914", result.isbn());
        assertEquals("데미안", result.title());
        assertEquals("헤르만 헤세", result.author());
        assertEquals(new BigDecimal("8.50"), result.averageRating());
        assertEquals(2, result.ratingCount());
        assertEquals(5, result.reviewCount());
        assertEquals(31, result.viewCount());

        assertFalse(result.isWished());
        assertTrue(result.isRead());

        assertEquals(1, result.topEmotions().size());
        assertEquals(
                new BigDecimal("0.820"),
                result.topEmotions().getFirst().score()
        );

        assertEquals(1, result.popularHashtags().size());
        assertEquals(
                "인생책",
                result.popularHashtags().getFirst().name()
        );
        assertEquals(
                12L,
                result.popularHashtags().getFirst().count()
        );
    }

    @Test
    void returnsFalseShelfStatesForGuest() {
        Book book = mockBook();

        when(bookRepository.findDetailById(BOOK_ID))
                .thenReturn(Optional.of(book));

        when(bookEmotionRepository
                .findTop3ByBook_IdOrderByMergedScoreDescEmotion_IdAsc(
                        BOOK_ID
                ))
                .thenReturn(List.of());

        when(hashtagRepository.findPopularByBookId(
                BOOK_ID,
                ReviewStatus.PUBLISHED,
                PageRequest.of(0, 5)
        )).thenReturn(List.of());

        BookDetailResponse result =
                bookDetailService.getDetail(
                        BOOK_ID,
                        null
                );

        assertFalse(result.isWished());
        assertFalse(result.isRead());

        verifyNoInteractions(userBookRepository);
    }

    @Test
    void rejectsUnknownBook() {
        when(bookRepository.findDetailById(BOOK_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> bookDetailService.getDetail(
                        BOOK_ID,
                        USER_ID
                )
        );

        verifyNoInteractions(
                bookEmotionRepository,
                userBookRepository,
                hashtagRepository
        );
    }

    private Book mockBook() {
        Book book = mock(Book.class);
        Genre genre = mock(Genre.class);

        when(book.getId()).thenReturn(BOOK_ID);
        when(book.getIsbn()).thenReturn("9788954699914");
        when(book.getTitle()).thenReturn("데미안");
        when(book.getAuthor()).thenReturn("헤르만 헤세");
        when(book.getPublisher()).thenReturn("민음사");
        when(book.getThumbnailUrl()).thenReturn("book.jpg");
        when(book.getPublishedAt())
                .thenReturn(LocalDate.of(2000, 12, 1));
        when(book.getContents()).thenReturn("책 소개");
        when(book.getToc()).thenReturn("목차");
        when(book.getAuthorIntro()).thenReturn("저자 소개");
        when(book.getGenre()).thenReturn(genre);
        when(book.getRatingSum()).thenReturn(17);
        when(book.getRatingCount()).thenReturn(2);
        when(book.getReviewCount()).thenReturn(5);
        when(book.getViewCount()).thenReturn(31);

        when(genre.getId()).thenReturn(8L);
        when(genre.getName()).thenReturn("문학");

        return book;
    }
}