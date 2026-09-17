package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.ReviewCreateRequest;
import com.shiori.review.dto.response.ReviewCreateResponse;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ReviewDraftCommandService {

    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final ReviewRepository reviewRepository;

    /** 작성자가 고른 도서와 제목·본문·별점을 임시 글에 저장한다. */
    @Transactional
    public ReviewCreateResponse createDraft(Long userId, ReviewCreateRequest request) {
        validateSupportedFields(request);

        User user = userRepository.findById(userId)
                .filter(found -> found.getDeletedAt() == null)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        Book book = request.bookId() == null
                ? null
                : bookRepository.findById(request.bookId())
                        .orElseThrow(() -> invalidField("bookId", "도서를 찾을 수 없습니다."));

        Review draft = Review.draft(user);
        draft.writeDraft(
                book,
                request.title(),
                request.content(),
                request.rating(),
                Set.of(),
                Set.of(),
                null
        );

        Review saved = reviewRepository.save(draft);
        return new ReviewCreateResponse(saved.getId(), saved.getStatus());
    }

    private void validateSupportedFields(ReviewCreateRequest request) {
        if (request.status() != ReviewStatus.DRAFT) {
            throw invalidField("status", "현재는 임시저장만 할 수 있습니다.");
        }
        // 미구현 필드를 조용히 누락시키지 않고 명확한 입력 오류로 알린다.
        if (request.isbn() != null) {
            throw invalidField("isbn", "ISBN 도서 연결은 아직 지원하지 않습니다.");
        }
        if (request.emotionIds() != null && !request.emotionIds().isEmpty()) {
            throw invalidField("emotionIds", "감정 연결은 아직 지원하지 않습니다.");
        }
        if (request.hashtags() != null && !request.hashtags().isEmpty()) {
            throw invalidField("hashtags", "해시태그 연결은 아직 지원하지 않습니다.");
        }
        if (request.imageIds() != null && !request.imageIds().isEmpty()) {
            throw invalidField("imageIds", "사진 연결은 아직 지원하지 않습니다.");
        }
        if (request.thumbnailImageId() != null) {
            throw invalidField("thumbnailImageId", "대표 사진 연결은 아직 지원하지 않습니다.");
        }
    }

    private BusinessException invalidField(String name, String message) {
        return new BusinessException(ErrorCode.INVALID_INPUT, Map.of(name, message));
    }
}
