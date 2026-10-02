package com.shiori.user.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.entity.UserBook;
import com.shiori.book.repository.UserBookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewBookmark;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewBookmarkRepository;
import com.shiori.user.dto.request.LibraryType;
import com.shiori.user.dto.response.LibraryListResponse;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LibraryQueryServiceTest {

    private static final Long USER_ID = 1L;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserBookRepository userBookRepository;

    @Mock
    private ReviewBookmarkRepository bookmarkRepository;

    private LibraryQueryService service;

    @BeforeEach
    void setUp() {
        service = new LibraryQueryService(
                userRepository,
                userBookRepository,
                bookmarkRepository
        );
    }

    @Test
    void readsBookmarks() {
        allowUser();

        Book book = book();
        Review review = mock(Review.class);
        ReviewBookmark bookmark = mock(ReviewBookmark.class);

        OffsetDateTime savedAt = time(1);

        when(review.getId()).thenReturn(10L);
        when(review.getTitle()).thenReturn("저장한 리뷰");
        when(review.getThumbnailUrl())
                .thenReturn("review.webp");
        when(review.getBook()).thenReturn(book);

        when(bookmark.getReview()).thenReturn(review);
        when(bookmark.getCreatedAt()).thenReturn(savedAt);

        PageRequest pageable = PageRequest.of(0, 12);

        when(bookmarkRepository.findLibraryBookmarks(
                USER_ID,
                ReviewStatus.PUBLISHED,
                pageable
        )).thenReturn(
                new PageImpl<>(
                        List.of(bookmark),
                        pageable,
                        1
                )
        );

        LibraryListResponse result =
                service.getLibrary(
                        USER_ID,
                        LibraryType.BOOKMARK,
                        pageable
                );

        assertEquals(1, result.content().size());
        assertEquals(
                10L,
                result.content().getFirst().review().id()
        );
        assertEquals(
                20L,
                result.content().getFirst().book().id()
        );
        assertEquals(
                savedAt,
                result.content().getFirst().savedAt()
        );
    }

    @Test
    void readsWishes() {
        allowUser();

        UserBook entry = mock(UserBook.class);
        Book book = book();
        OffsetDateTime savedAt = time(2);
        PageRequest pageable = PageRequest.of(0, 12);

        when(entry.getBook()).thenReturn(book);
        when(entry.getCreatedAt()).thenReturn(savedAt);

        when(userBookRepository.findLibraryBooks(
                USER_ID,
                ShelfStatus.WISH,
                pageable
        )).thenReturn(
                new PageImpl<>(
                        List.of(entry),
                        pageable,
                        1
                )
        );

        LibraryListResponse result =
                service.getLibrary(
                        USER_ID,
                        LibraryType.WISH,
                        pageable
                );

        assertEquals(1, result.content().size());
        assertEquals(
                20L,
                result.content().getFirst().book().id()
        );
        assertNull(
                result.content().getFirst().review()
        );
        assertEquals(
                savedAt,
                result.content().getFirst().savedAt()
        );
    }

    @Test
    void readsReadBooks() {
        allowUser();

        UserBook entry = mock(UserBook.class);
        Book book = book();
        OffsetDateTime readAt = time(3);
        PageRequest pageable = PageRequest.of(0, 12);

        when(entry.getBook()).thenReturn(book);
        when(entry.getReadAt()).thenReturn(readAt);

        when(userBookRepository.findReadLibraryBooks(
                USER_ID,
                ShelfStatus.READ,
                pageable
        )).thenReturn(
                new PageImpl<>(
                        List.of(entry),
                        pageable,
                        1
                )
        );

        LibraryListResponse result =
                service.getLibrary(
                        USER_ID,
                        LibraryType.READ,
                        pageable
                );

        assertEquals(1, result.content().size());
        assertEquals(
                readAt,
                result.content().getFirst().savedAt()
        );
        assertNull(
                result.content().getFirst().review()
        );
    }

    @Test
    void rejectsMissingUser() {
        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> service.getLibrary(
                        USER_ID,
                        LibraryType.WISH,
                        PageRequest.of(0, 12)
                )
        );

        verify(userRepository)
                .findByIdAndDeletedAtIsNull(USER_ID);
    }

    private void allowUser() {
        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(
                        Optional.of(mock(User.class))
                );
    }

    private Book book() {
        Book book = mock(Book.class);

        when(book.getId()).thenReturn(20L);
        when(book.getTitle()).thenReturn("데미안");
        when(book.getAuthor()).thenReturn("헤르만 헤세");
        when(book.getThumbnailUrl())
                .thenReturn("book.webp");

        return book;
    }

    private OffsetDateTime time(int day) {
        return OffsetDateTime.of(
                2026,
                10,
                day,
                12,
                0,
                0,
                0,
                ZoneOffset.UTC
        );
    }
}