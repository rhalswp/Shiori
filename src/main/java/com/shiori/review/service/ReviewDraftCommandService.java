package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.ReviewCreateRequest;
import com.shiori.review.dto.response.ReviewCreateResponse;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.HashtagRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ReviewDraftCommandService {

    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final EmotionRepository emotionRepository;
    private final HashtagRepository hashtagRepository;
    private final ReviewRepository reviewRepository;

    /** 작성자가 고른 도서·감정·해시태그와 제목·본문·별점을 임시 글에 저장한다. */
    @Transactional
    public ReviewCreateResponse createDraft(Long userId, ReviewCreateRequest request) {
        if (request.status() != ReviewStatus.DRAFT) {
            throw invalidField("status", "임시저장 상태만 만들 수 있습니다.");
        }

        User user = userRepository.findById(userId)
                .filter(found -> found.getDeletedAt() == null)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        Review draft = Review.draft(user);
        writeDraftFields(draft, request);

        Review saved = reviewRepository.save(draft);
        return new ReviewCreateResponse(saved.getId(), saved.getStatus());
    }

    /** 본인이 작성한 임시 글의 내용을 다시 저장한다. */
    @Transactional
    public ReviewCreateResponse updateDraft(
            Long userId, Long reviewId, ReviewCreateRequest request
    ) {
        if (request.status() != ReviewStatus.DRAFT) {
            throw invalidField("status", "임시 글 수정에는 DRAFT 상태가 필요합니다.");
        }
        userRepository.findById(userId)
                .filter(user -> user.getDeletedAt() == null)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));

        Review draft = reviewRepository.findForUpdateById(reviewId)
                .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_NOT_FOUND));
        if (draft.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.RESOURCE_DELETED);
        }
        if (!draft.getUser().getId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        if (draft.getStatus() != ReviewStatus.DRAFT) {
            throw invalidField("status", "임시 글만 수정할 수 있습니다.");
        }

        writeDraftFields(draft, request);
        return new ReviewCreateResponse(draft.getId(), draft.getStatus());
    }

    /** 발행 요청의 입력값도 임시저장과 같은 규칙으로 글에 반영한다. */
    void writeDraftFields(Review draft, ReviewCreateRequest request) {
        validateSupportedFields(request);
        Book book = request.bookId() == null
                ? null
                : bookRepository.findById(request.bookId())
                        .orElseThrow(() -> invalidField("bookId", "도서를 찾을 수 없습니다."));
        Set<Emotion> emotions = findEmotions(request.emotionIds());
        Set<Hashtag> hashtags = findOrCreateHashtags(request.hashtags());
        draft.writeDraft(
                book,
                request.title(),
                request.content(),
                request.rating(),
                emotions,
                hashtags,
                null
        );
    }

    private void validateSupportedFields(ReviewCreateRequest request) {
        // 미구현 필드를 조용히 누락시키지 않고 명확한 입력 오류로 알린다.
        if (request.isbn() != null) {
            throw invalidField("isbn", "ISBN 도서 연결은 아직 지원하지 않습니다.");
        }
        if (request.imageIds() != null && !request.imageIds().isEmpty()) {
            throw invalidField("imageIds", "사진 연결은 아직 지원하지 않습니다.");
        }
        if (request.thumbnailImageId() != null) {
            throw invalidField("thumbnailImageId", "대표 사진 연결은 아직 지원하지 않습니다.");
        }
    }

    /** 입력한 감정 ID를 조회하고, 없는 감정이 섞여 있으면 저장을 중단한다. */
    private Set<Emotion> findEmotions(List<Long> emotionIds) {
        if (emotionIds == null || emotionIds.isEmpty()) {
            return Set.of();
        }

        Set<Long> uniqueIds = new HashSet<>(emotionIds);
        if (uniqueIds.contains(null)) {
            throw invalidField("emotionIds", "감정 ID를 확인해 주세요.");
        }
        Set<Emotion> emotions = new HashSet<>(emotionRepository.findAllById(uniqueIds));
        if (emotions.size() != uniqueIds.size()) {
            throw invalidField("emotionIds", "존재하지 않는 감정이 포함되어 있습니다.");
        }
        return emotions;
    }

    /** 기존 태그는 재사용하고, 새 태그는 저장한 뒤 임시 글에 연결한다. */
    private Set<Hashtag> findOrCreateHashtags(List<String> names) {
        if (names == null || names.isEmpty()) {
            return Set.of();
        }
        if (names.size() > 10) {
            throw invalidField("hashtags", "해시태그는 최대 10개까지 등록할 수 있습니다.");
        }

        Set<Hashtag> hashtags = new HashSet<>();
        Set<String> uniqueNames = new HashSet<>();
        for (String name : names) {
            if (name == null || name.isBlank()) {
                throw invalidField("hashtags", "해시태그 이름을 입력해 주세요.");
            }
            String trimmedName = name.trim();
            if (trimmedName.length() > 50) {
                throw invalidField("hashtags", "해시태그 이름은 50자 이하여야 합니다.");
            }
            if (uniqueNames.add(trimmedName)) {
                hashtags.add(hashtagRepository.findByName(trimmedName)
                        .orElseGet(() -> hashtagRepository.save(Hashtag.create(trimmedName))));
            }
        }
        return hashtags;
    }

    private BusinessException invalidField(String name, String message) {
        return new BusinessException(ErrorCode.INVALID_INPUT, Map.of(name, message));
    }
}
