package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.ReviewImage;
import com.shiori.review.repository.ReviewImageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Objects;

@Service
public class ReviewImageDeleteService {

    private final ReviewImageRepository imageRepository;
    private final ImageCleanupTaskService cleanupTaskService;
    private final ImageDeletionRetryService retryService;

    public ReviewImageDeleteService(
            ReviewImageRepository imageRepository,
            ImageCleanupTaskService cleanupTaskService,
            ImageDeletionRetryService retryService
    ) {
        this.imageRepository = imageRepository;
        this.cleanupTaskService = cleanupTaskService;
        this.retryService = retryService;
    }

    @Transactional
    public void delete(
            Long userId,
            Long imageId
    ) {
        ReviewImage image = imageRepository.findForDelete(
                imageId
        ).orElseThrow(
                () -> new BusinessException(
                        ErrorCode.REVIEW_IMAGE_NOT_FOUND
                )
        );

        if (!Objects.equals(
                image.getUser().getId(),
                userId
        )) {
            throw new BusinessException(
                    ErrorCode.FORBIDDEN
            );
        }

        if (image.getReview() != null) {
            throw new BusinessException(
                    ErrorCode.REVIEW_IMAGE_NOT_FOUND
            );
        }

        String imageUrl = image.getImageUrl();

        imageRepository.delete(image);
        cleanupTaskService.enqueuePending(imageUrl);

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        retryService.retryNow(imageUrl);
                    }
                }
        );
    }
}