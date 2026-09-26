package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.storage.ImageStorage;
import com.shiori.review.entity.ReviewImage;
import com.shiori.review.repository.ReviewImageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.Objects;

@Service
public class ReviewImageDeleteService {

    private static final Logger log =
            LoggerFactory.getLogger(
                    ReviewImageDeleteService.class
            );

    private final ReviewImageRepository imageRepository;
    private final ImageStorage imageStorage;
    private final ImageCleanupTaskService cleanupTaskService;

    public ReviewImageDeleteService(
            ReviewImageRepository imageRepository,
            ImageStorage imageStorage,
            ImageCleanupTaskService cleanupTaskService
    ) {
        this.imageRepository = imageRepository;
        this.imageStorage = imageStorage;
        this.cleanupTaskService = cleanupTaskService;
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

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        deleteFromStorage(imageUrl);
                    }
                }
        );
    }

    private void deleteFromStorage(String imageUrl) {
        try {
            imageStorage.delete(imageUrl);
        } catch (RuntimeException exception) {
            log.warn(
                    "리뷰 이미지 삭제 실패, 재시도 작업 등록: {}",
                    imageUrl,
                    exception
            );

            cleanupTaskService.enqueue(
                    imageUrl,
                    exception
            );
        }
    }
}