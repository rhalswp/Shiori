package com.shiori.book.service;

import com.shiori.book.dto.response.BookDetailResponse;
import com.shiori.book.entity.Book;
import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.entity.UserBook;
import com.shiori.book.repository.BookEmotionRepository;
import com.shiori.book.repository.BookRepository;
import com.shiori.book.repository.UserBookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.HashtagRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookDetailService {

    private static final int POPULAR_HASHTAG_LIMIT = 5;

    private final BookRepository bookRepository;
    private final BookEmotionRepository bookEmotionRepository;
    private final UserBookRepository userBookRepository;
    private final HashtagRepository hashtagRepository;

    public BookDetailResponse getDetail(
            Long bookId,
            Long viewerId
    ) {
        Book book = bookRepository.findDetailById(bookId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.BOOK_NOT_FOUND
                        )
                );

        Optional<UserBook> userBook =
                viewerId == null
                        ? Optional.empty()
                        : userBookRepository
                        .findByUser_IdAndBook_Id(
                                viewerId,
                                bookId
                        );

        List<BookDetailResponse.EmotionInfo> topEmotions =
                bookEmotionRepository
                        .findTop3ByBook_IdOrderByMergedScoreDescEmotion_IdAsc(
                                bookId
                        )
                        .stream()
                        .map(bookEmotion ->
                                new BookDetailResponse.EmotionInfo(
                                        bookEmotion.getEmotion().getId(),
                                        bookEmotion.getEmotion().getName(),
                                        bookEmotion.getMergedScore()
                                )
                        )
                        .toList();

        List<BookDetailResponse.HashtagInfo> popularHashtags =
                hashtagRepository.findPopularByBookId(
                                bookId,
                                ReviewStatus.PUBLISHED,
                                PageRequest.of(
                                        0,
                                        POPULAR_HASHTAG_LIMIT
                                )
                        )
                        .stream()
                        .map(hashtag ->
                                new BookDetailResponse.HashtagInfo(
                                        hashtag.getId(),
                                        hashtag.getName(),
                                        hashtag.getUsageCount()
                                )
                        )
                        .toList();

        return new BookDetailResponse(
                book.getId(),
                book.getIsbn(),
                book.getTitle(),
                book.getAuthor(),
                book.getPublisher(),
                book.getThumbnailUrl(),
                book.getPublishedAt(),
                book.getContents(),
                book.getToc(),
                book.getAuthorIntro(),
                new BookDetailResponse.GenreInfo(
                        book.getGenre().getId(),
                        book.getGenre().getName()
                ),
                averageRating(book),
                book.getRatingCount(),
                book.getReviewCount(),
                book.getViewCount(),
                isStatus(userBook, ShelfStatus.WISH),
                isStatus(userBook, ShelfStatus.READ),
                topEmotions,
                popularHashtags
        );
    }

    private boolean isStatus(
            Optional<UserBook> userBook,
            ShelfStatus status
    ) {
        return userBook
                .map(entry ->
                        entry.getShelfStatus() == status
                )
                .orElse(false);
    }

    private BigDecimal averageRating(Book book) {
        if (book.getRatingCount() == 0) {
            return BigDecimal.ZERO;
        }

        return BigDecimal.valueOf(book.getRatingSum())
                .divide(
                        BigDecimal.valueOf(
                                book.getRatingCount()
                        ),
                        2,
                        RoundingMode.HALF_UP
                );
    }
}