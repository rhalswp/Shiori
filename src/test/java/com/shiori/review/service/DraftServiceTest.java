package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.ReviewWriteRequest;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import com.shiori.book.service.BookSelectionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DraftServiceTest {

    private UserRepository userRepository;
    private ReviewRepository reviewRepository;
    private BookRepository bookRepository;
    private DraftService draftService;
    private BookSelectionService bookSelectionService;

    @BeforeEach
    void setUp() {
        userRepository =
                mock(UserRepository.class);
        reviewRepository =
                mock(ReviewRepository.class);
        bookRepository =
                mock(BookRepository.class);
        bookSelectionService =
                mock(BookSelectionService.class);

        draftService = new DraftService(
                userRepository,
                reviewRepository,
                bookRepository,
                bookSelectionService
        );
    }

    @Test
    void createsDraftWithRequestedText() {
        User user = mock(User.class);
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> {
            Review draft = invocation.getArgument(0);
            assertEquals(ReviewStatus.DRAFT, draft.getStatus());
            assertEquals(user, draft.getUser());
            assertEquals("작성 중인 제목", draft.getTitle());
            assertEquals("작성 중인 본문", draft.getContent());
            // 저장 결과의 ID를 반환해 서비스의 반환값까지 확인한다.
            Review saved = mock(Review.class);
            when(saved.getId()).thenReturn(12L);
            return saved;
        });

        assertEquals(12L, draftService.create(7L, textRequest()));
    }

    @Test
    void rejectsDeletedUser() {
        User user = mock(User.class);
        when(user.getDeletedAt()).thenReturn(OffsetDateTime.now());
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> draftService.create(7L, textRequest()));

        assertEquals(ErrorCode.UNAUTHORIZED, exception.getErrorCode());
        verifyNoInteractions(reviewRepository);
    }

    @Test
    void rejectsFieldsNotYetSupportedByDraftCreation() {
        ReviewWriteRequest request =
                new ReviewWriteRequest(
                        "제목",
                        "본문",
                        null,
                        null,
                        (short) 5,
                        null,
                        null,
                        null,
                        null,
                        ReviewStatus.DRAFT
                );

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> draftService.create(
                                7L,
                                request
                        )
                );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );

        verifyNoInteractions(reviewRepository);
    }

    @Test
    void updatesOnlyOwnDraftText() {
        User author = mock(User.class);
        when(author.getId()).thenReturn(7L);
        Review draft = Review.draft(author);
        when(userRepository.findById(7L)).thenReturn(Optional.of(author));
        when(reviewRepository.findById(12L)).thenReturn(Optional.of(draft));

        draftService.updateText(7L, 12L, "수정한 제목", "수정한 본문");

        assertEquals("수정한 제목", draft.getTitle());
        assertEquals("수정한 본문", draft.getContent());
    }

    @Test
    void rejectsAnotherUsersDraft() {
        User author = mock(User.class);
        User requester = mock(User.class);
        when(author.getId()).thenReturn(8L);
        when(requester.getId()).thenReturn(7L);
        Review draft = Review.draft(author);
        when(userRepository.findById(7L)).thenReturn(Optional.of(requester));
        when(reviewRepository.findById(12L)).thenReturn(Optional.of(draft));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> draftService.updateText(7L, 12L, "다른 사람 글", "본문"));

        assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
        assertNull(draft.getTitle());
    }

    @Test
    void linksExistingBookToOwnDraft() {
        User author = mock(User.class);
        Book book = mock(Book.class);
        when(author.getId()).thenReturn(7L);
        Review draft = Review.draft(author);
        when(userRepository.findById(7L)).thenReturn(Optional.of(author));
        when(reviewRepository.findById(12L)).thenReturn(Optional.of(draft));
        when(bookRepository.findById(20L)).thenReturn(Optional.of(book));

        draftService.updateBook(7L, 12L, 20L);

        assertEquals(book, draft.getBook());
    }

    @Test
    void rejectsUnknownBookWithoutChangingDraft() {
        User author = mock(User.class);
        when(author.getId()).thenReturn(7L);
        Review draft = Review.draft(author);
        when(userRepository.findById(7L)).thenReturn(Optional.of(author));
        when(reviewRepository.findById(12L)).thenReturn(Optional.of(draft));
        when(bookRepository.findById(20L)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> draftService.updateBook(7L, 12L, 20L));

        assertEquals(ErrorCode.BOOK_NOT_FOUND, exception.getErrorCode());
        assertNull(draft.getBook());
    }

    @Test
    void rejectsAnotherUsersBookChange() {
        User author = mock(User.class);
        User requester = mock(User.class);
        when(author.getId()).thenReturn(8L);
        when(requester.getId()).thenReturn(7L);
        Review draft = Review.draft(author);
        when(userRepository.findById(7L)).thenReturn(Optional.of(requester));
        when(reviewRepository.findById(12L)).thenReturn(Optional.of(draft));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> draftService.updateBook(7L, 12L, 20L));

        assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
        verifyNoInteractions(bookRepository);
    }
    private ReviewWriteRequest textRequest() {
        return new ReviewWriteRequest("작성 중인 제목", "작성 중인 본문", null,
                null, null, null, null, null, null, ReviewStatus.DRAFT);
    }
    @Test
    void createsDraftWithSelectedBook() {
        User user = mock(User.class);
        Book selectedBook = mock(Book.class);
        String isbn = "9788954699914";

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(user));

        when(bookSelectionService.resolve(
                null,
                isbn
        )).thenReturn(selectedBook);

        when(reviewRepository.save(
                any(Review.class)
        )).thenAnswer(invocation -> {
            Review draft =
                    invocation.getArgument(0);

            assertEquals(
                    selectedBook,
                    draft.getBook()
            );

            Review saved = mock(Review.class);

            when(saved.getId())
                    .thenReturn(12L);

            return saved;
        });

        ReviewWriteRequest request =
                new ReviewWriteRequest(
                        "도서를 선택한 리뷰",
                        "본문",
                        null,
                        isbn,
                        null,
                        null,
                        null,
                        null,
                        null,
                        ReviewStatus.DRAFT
                );

        Long reviewId =
                draftService.create(7L, request);

        assertEquals(12L, reviewId);

        verify(bookSelectionService)
                .resolve(null, isbn);
    }
}
