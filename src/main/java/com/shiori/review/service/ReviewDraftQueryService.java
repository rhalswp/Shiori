package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.response.DraftListResponse;
import com.shiori.review.dto.response.DraftSummaryResponse;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReviewDraftQueryService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;

    @Transactional(readOnly = true)
    public DraftListResponse getMyDrafts(
            Long userId,
            int page,
            int size
    ) {
        activeUser(userId);
        validatePage(page, size);

        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("updatedAt"),
                        Sort.Order.desc("id")
                )
        );

        Page<Review> drafts =
                reviewRepository
                        .findByUser_IdAndStatusAndDeletedAtIsNull(
                                userId,
                                ReviewStatus.DRAFT,
                                pageable
                        );

        return new DraftListResponse(
                drafts.getContent()
                        .stream()
                        .map(this::toSummary)
                        .toList(),
                drafts.getNumber(),
                drafts.getSize(),
                drafts.getTotalElements(),
                drafts.getTotalPages(),
                drafts.isFirst(),
                drafts.isLast()
        );
    }

    private DraftSummaryResponse toSummary(Review review) {
        String bookTitle = review.getBook() == null
                ? null
                : review.getBook().getTitle();

        return new DraftSummaryResponse(
                review.getId(),
                review.getTitle(),
                bookTitle,
                review.getUpdatedAt()
        );
    }

    private void validatePage(int page, int size) {
        if (page < 0) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT,
                    Map.of(
                            "page",
                            "페이지 번호는 0 이상이어야 합니다."
                    )
            );
        }

        if (size < 1 || size > 50) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT,
                    Map.of(
                            "size",
                            "페이지 크기는 1~50이어야 합니다."
                    )
            );
        }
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