package com.shiori.review.service;

import com.shiori.review.dto.response.DraftListResponse;
import com.shiori.review.dto.response.DraftSummaryResponse;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewDraftQueryService {

    private final ReviewRepository reviewRepository;

    /** 로그인한 사용자의 삭제되지 않은 임시 글만 최근 수정 순서로 조회한다. */
    @Transactional(readOnly = true)
    public DraftListResponse getMyDrafts(Long userId) {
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
