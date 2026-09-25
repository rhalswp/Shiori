package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.book.service.BookSelectionService;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.ReviewWriteRequest;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DraftService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final BookRepository bookRepository;
    private final BookSelectionService bookSelectionService;
    private final EmotionService emotionService;
    private final ImageAttachService imageService;
    private final HashtagService hashtagService;

    public DraftService(
            UserRepository userRepository,
            ReviewRepository reviewRepository,
            BookRepository bookRepository,
            BookSelectionService bookSelectionService,
            EmotionService emotionService,
            ImageAttachService imageService,
            HashtagService hashtagService
    ) {
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.bookRepository = bookRepository;
        this.bookSelectionService = bookSelectionService;
        this.emotionService = emotionService;
        this.imageService = imageService;
        this.hashtagService = hashtagService;
    }

    /** 입력한 항목과 선택한 도서로 임시글을 만든다. */
    @Transactional
    public Long create(
            Long userId,
            ReviewWriteRequest request
    ) {
        if (request == null
                || request.status() != ReviewStatus.DRAFT
                || request.title() != null
                && request.title().length() > 200
                || request.isbn() != null) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT
            );
        }

        User user = activeUser(userId);

        Book selectedBook = bookSelectionService.resolve(
                request.bookId()
        );

        Review draft = Review.draft(user);

        draft.writeDraftText(
                request.title(),
                request.content()
        );

        draft.changeDraftBook(selectedBook);

        draft.changeDraftEmotions(
                emotionService.resolve(
                        request.emotionIds() == null
                                ? java.util.List.of()
                                : request.emotionIds()
                )
        );

        draft.changeDraftRating(
                request.rating()
        );

        draft.changeDraftHashtags(
                hashtagService.resolve(
                        request.hashtags() == null
                                ? java.util.List.of()
                                : request.hashtags()
                )
        );

        Review saved = reviewRepository.save(draft);

        imageService.attach(
                userId,
                saved,
                request.imageIds(),
                request.thumbnailImageId()
        );

        return saved.getId();
    }

    /** 임시글의 제목과 본문을 수정한다. */
    @Transactional
    public void updateText(
            Long userId,
            Long reviewId,
            String title,
            String content
    ) {
        Review review = ownDraft(
                userId,
                reviewId
        );

        if (title != null && title.length() > 200) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT
            );
        }

        review.writeDraftText(
                title,
                content
        );
    }

    /** 임시글의 도서를 변경하거나 선택을 해제한다. */
    @Transactional
    public void updateBook(
            Long userId,
            Long reviewId,
            Long bookId
    ) {
        Review review = ownDraft(
                userId,
                reviewId
        );

        if (bookId != null && bookId <= 0) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT
            );
        }

        Book book = bookId == null
                ? null
                : bookRepository.findById(bookId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.BOOK_NOT_FOUND
                        )
                );

        review.changeDraftBook(book);
    }

    /** 임시글의 별점을 변경하거나 선택을 해제한다. */
    @Transactional
    public void updateRating(
            Long userId,
            Long reviewId,
            Short rating
    ) {
        Review review = ownDraft(
                userId,
                reviewId
        );

        if (rating != null
                && (rating < 1 || rating > 10)) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT
            );
        }

        review.changeDraftRating(rating);
    }

    private Review ownDraft(
            Long userId,
            Long reviewId
    ) {
        User user = activeUser(userId);

        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.REVIEW_NOT_FOUND
                        )
                );

        if (review.getDeletedAt() != null) {
            throw new BusinessException(
                    ErrorCode.RESOURCE_DELETED
            );
        }

        if (!user.getId().equals(
                review.getUser().getId()
        )) {
            throw new BusinessException(
                    ErrorCode.FORBIDDEN
            );
        }

        if (review.getStatus() != ReviewStatus.DRAFT) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT
            );
        }

        return review;
    }

    private User activeUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.UNAUTHORIZED
                        )
                );

        if (user.getDeletedAt() != null) {
            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }

        return user;
    }
}