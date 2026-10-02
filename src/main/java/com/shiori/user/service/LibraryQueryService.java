package com.shiori.user.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.entity.UserBook;
import com.shiori.book.repository.UserBookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewBookmark;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewBookmarkRepository;
import com.shiori.user.dto.request.LibraryType;
import com.shiori.user.dto.response.LibraryItemResponse;
import com.shiori.user.dto.response.LibraryListResponse;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LibraryQueryService {

    private final UserRepository userRepository;
    private final UserBookRepository userBookRepository;
    private final ReviewBookmarkRepository bookmarkRepository;

    @Transactional(readOnly = true)
    public LibraryListResponse getLibrary(
            Long userId,
            LibraryType type,
            Pageable pageable
    ) {
        validateUser(userId);

        return switch (type) {
            case BOOKMARK -> bookmarks(userId, pageable);
            case WISH -> books(
                    userBookRepository.findLibraryBooks(
                            userId,
                            ShelfStatus.WISH,
                            pageable
                    ),
                    false
            );
            case READ -> books(
                    userBookRepository.findReadLibraryBooks(
                            userId,
                            ShelfStatus.READ,
                            pageable
                    ),
                    true
            );
        };
    }

    private LibraryListResponse bookmarks(
            Long userId,
            Pageable pageable
    ) {
        Page<ReviewBookmark> page =
                bookmarkRepository.findLibraryBookmarks(
                        userId,
                        ReviewStatus.PUBLISHED,
                        pageable
                );

        List<LibraryItemResponse> content =
                page.getContent()
                        .stream()
                        .map(this::bookmarkItem)
                        .toList();

        return response(page, content);
    }

    private LibraryListResponse books(
            Page<UserBook> page,
            boolean read
    ) {
        List<LibraryItemResponse> content =
                page.getContent()
                        .stream()
                        .map(entry -> new LibraryItemResponse(
                                bookInfo(entry.getBook()),
                                null,
                                read
                                        ? entry.getReadAt()
                                        : entry.getCreatedAt()
                        ))
                        .toList();

        return response(page, content);
    }

    private LibraryItemResponse bookmarkItem(
            ReviewBookmark bookmark
    ) {
        Review review = bookmark.getReview();

        return new LibraryItemResponse(
                bookInfo(review.getBook()),
                new LibraryItemResponse.ReviewInfo(
                        review.getId(),
                        review.getTitle(),
                        review.getThumbnailUrl()
                ),
                bookmark.getCreatedAt()
        );
    }

    private LibraryItemResponse.BookInfo bookInfo(
            Book book
    ) {
        return new LibraryItemResponse.BookInfo(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getThumbnailUrl()
        );
    }

    private LibraryListResponse response(
            Page<?> page,
            List<LibraryItemResponse> content
    ) {
        return new LibraryListResponse(
                content,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }

    private void validateUser(Long userId) {
        userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );
    }
}