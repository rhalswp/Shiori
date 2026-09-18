package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.response.DraftListResponse;
import com.shiori.review.dto.response.DraftSummaryResponse;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewDraftQueryService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;

    /** 로그인한 사용자의 삭제되지 않은 임시 글만 최근 수정 순서로 조회한다. */
    @Transactional(readOnly = true)
    public DraftListResponse getMyDrafts(Long userId) {
        // 탈퇴 전에 발급된 토큰이어도 탈퇴한 사용자의 임시 글은 보여주지 않는다.
        userRepository.findById(userId)
                .filter(user -> user.getDeletedAt() == null)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));

        return new DraftListResponse(
                reviewRepository
                        .findByUser_IdAndStatusAndDeletedAtIsNullOrderByUpdatedAtDesc(
                                userId,
                                ReviewStatus.DRAFT
                        )
                        .stream()
                        .map(this::toSummary)
                        .toList()
        );
    }

    private DraftSummaryResponse toSummary(Review review) {
        return new DraftSummaryResponse(
                review.getId(),
                review.getTitle(),
                review.getBook() == null ? null : review.getBook().getTitle(),
                review.getUpdatedAt()
        );
    }
}
