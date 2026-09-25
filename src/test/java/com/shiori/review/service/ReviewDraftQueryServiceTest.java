package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.response.DraftListResponse;
import com.shiori.review.entity.Review;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ReviewDraftQueryServiceTest {

    private UserRepository userRepository;
    private ReviewRepository reviewRepository;
    private ReviewDraftQueryService queryService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        reviewRepository = mock(ReviewRepository.class);

        queryService = new ReviewDraftQueryService(
                userRepository,
                reviewRepository
        );
    }

    @Test
    void returnsUserDrafts() {
        User user = mock(User.class);
        Review draft = mock(Review.class);
        Book book = mock(Book.class);
        OffsetDateTime updatedAt =
                OffsetDateTime.now();

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(user));

        when(draft.getId()).thenReturn(12L);
        when(draft.getTitle())
                .thenReturn("작성 중인 리뷰");
        when(draft.getBook()).thenReturn(book);
        when(book.getTitle()).thenReturn("데미안");
        when(draft.getUpdatedAt())
                .thenReturn(updatedAt);

        when(reviewRepository
                .findByUser_IdAndStatusAndDeletedAtIsNull(
                        eq(7L),
                        any(),
                        any()
                ))
                .thenReturn(
                        new PageImpl<>(
                                List.of(draft),
                                PageRequest.of(0, 20),
                                21
                        )
                );

        DraftListResponse response =
                queryService.getMyDrafts(
                        7L,
                        0,
                        20
                );

        assertEquals(
                1,
                response.content().size()
        );
        assertEquals(
                12L,
                response.content().getFirst().id()
        );
        assertEquals(
                "작성 중인 리뷰",
                response.content().getFirst().title()
        );
        assertEquals(
                "데미안",
                response.content().getFirst().bookTitle()
        );
        assertEquals(
                updatedAt,
                response.content().getFirst().updatedAt()
        );
        assertEquals(0, response.page());
        assertEquals(20, response.size());
        assertEquals(
                21L,
                response.totalElements()
        );
        assertEquals(
                2,
                response.totalPages()
        );
        assertEquals(true, response.first());
        assertEquals(false, response.last());
    }

    @Test
    void rejectsInvalidPage() {
        User user = mock(User.class);

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(user));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> queryService.getMyDrafts(
                        7L,
                        -1,
                        20
                )
        );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );
        verifyNoInteractions(reviewRepository);
    }

    @Test
    void rejectsInvalidSize() {
        User user = mock(User.class);

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(user));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> queryService.getMyDrafts(
                        7L,
                        0,
                        51
                )
        );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );
        verifyNoInteractions(reviewRepository);
    }

    @Test
    void rejectsDeletedUser() {
        User user = mock(User.class);

        when(user.getDeletedAt())
                .thenReturn(OffsetDateTime.now());
        when(userRepository.findById(7L))
                .thenReturn(Optional.of(user));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> queryService.getMyDrafts(
                        7L,
                        0,
                        20
                )
        );

        assertEquals(
                ErrorCode.UNAUTHORIZED,
                exception.getErrorCode()
        );
        verifyNoInteractions(reviewRepository);
    }
}