package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.ReviewWriteRequest;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
class DraftServiceTest {

    private UserRepository userRepository;
    private ReviewRepository reviewRepository;
    private BookRepository bookRepository;
    private DraftService draftService;
    private HashtagService hashtagService;
    private ImageAttachService imageService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        reviewRepository = mock(ReviewRepository.class);
        bookRepository = mock(BookRepository.class);
        imageService = mock(ImageAttachService.class);
        hashtagService = mock(HashtagService.class);

        when(hashtagService.resolve(anyList())).thenReturn(Set.of());

        draftService = new DraftService(
                userRepository,
                reviewRepository,
                bookRepository,
                imageService,
                hashtagService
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
        ReviewWriteRequest request = new ReviewWriteRequest("제목", "본문", 10L,
                null, null, null, null, null, null, ReviewStatus.DRAFT);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> draftService.create(7L, request));

        assertEquals(ErrorCode.INVALID_INPUT, exception.getErrorCode());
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

    @Test
    void updatesOwnDraftRating() {
        User author = mock(User.class);
        when(author.getId()).thenReturn(7L);

        Review draft = Review.draft(author);

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(author));
        when(reviewRepository.findById(12L))
                .thenReturn(Optional.of(draft));

        draftService.updateRating(7L, 12L, (short) 9);

        assertEquals((short) 9, draft.getRating());

        draftService.updateRating(7L, 12L, null);

        assertNull(draft.getRating());
    }

    @Test
    void rejectsInvalidDraftRating() {
        User author = mock(User.class);
        when(author.getId()).thenReturn(7L);

        Review draft = Review.draft(author);

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(author));
        when(reviewRepository.findById(12L))
                .thenReturn(Optional.of(draft));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> draftService.updateRating(
                        7L,
                        12L,
                        (short) 11
                )
        );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );
        assertNull(draft.getRating());
    }

    @Test
    void createsDraftWithRating() {
        User user = mock(User.class);

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(user));

        when(reviewRepository.save(any(Review.class)))
                .thenAnswer(invocation -> {
                    Review draft = invocation.getArgument(0);

                    assertEquals((short) 9, draft.getRating());

                    Review saved = mock(Review.class);
                    when(saved.getId()).thenReturn(12L);
                    return saved;
                });

        ReviewWriteRequest request = new ReviewWriteRequest(
                "별점을 입력한 리뷰",
                "작성 중인 본문",
                null,
                null,
                (short) 9,
                null,
                null,
                null,
                null,
                ReviewStatus.DRAFT
        );

        assertEquals(
                12L,
                draftService.create(7L, request)
        );
    }

    @Test
    void createsDraftWithHashtags() {
        User user = mock(User.class);
        Hashtag novel = Hashtag.create("소설");
        Hashtag growth = Hashtag.create("성장");

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(user));

        when(hashtagService.resolve(
                List.of("소설", "성장")
        )).thenReturn(Set.of(novel, growth));

        when(reviewRepository.save(any(Review.class)))
                .thenAnswer(invocation -> {
                    Review draft = invocation.getArgument(0);

                    assertEquals(
                            Set.of(novel, growth),
                            draft.getHashtags()
                    );

                    Review saved = mock(Review.class);
                    when(saved.getId()).thenReturn(12L);
                    return saved;
                });

        ReviewWriteRequest request = new ReviewWriteRequest(
                "제목",
                "본문",
                null,
                null,
                null,
                null,
                List.of("소설", "성장"),
                null,
                null,
                ReviewStatus.DRAFT
        );

        assertEquals(
                12L,
                draftService.create(7L, request)
        );

        verify(hashtagService)
                .resolve(List.of("소설", "성장"));
    }

    @Test
    void createsDraftWithImages() {
        User user = mock(User.class);
        Review saved = mock(Review.class);

        ReviewWriteRequest request = new ReviewWriteRequest(
                "이미지가 있는 제목",
                "이미지가 있는 본문",
                null,
                null,
                null,
                null,
                null,
                List.of(30L, 31L),
                31L,
                ReviewStatus.DRAFT
        );

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(user));

        when(reviewRepository.save(any(Review.class)))
                .thenReturn(saved);

        when(saved.getId()).thenReturn(12L);

        Long reviewId = draftService.create(7L, request);

        assertEquals(12L, reviewId);

        verify(imageService).attach(
                7L,
                saved,
                List.of(30L, 31L),
                31L
        );
    }

    private ReviewWriteRequest textRequest() {
        return new ReviewWriteRequest("작성 중인 제목", "작성 중인 본문", null,
                null, null, null, null, null, null, ReviewStatus.DRAFT);
    }
}