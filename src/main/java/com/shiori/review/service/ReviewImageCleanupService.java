package com.shiori.review.service;

import com.shiori.global.storage.ImageStorage;
import com.shiori.review.entity.ReviewImage;
import com.shiori.review.repository.ReviewImageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class ReviewImageCleanupService {

    private static final Logger log =
            LoggerFactory.getLogger(
                    ReviewImageCleanupService.class
            );

    private static final int EXPIRATION_HOURS = 24;
    private static final int MAX_DELETE_ATTEMPTS = 3;

    private final ReviewImageRepository imageRepository;
    private final ImageStorage imageStorage;

    public ReviewImageCleanupService(
            ReviewImageRepository imageRepository,
            ImageStorage imageStorage
    ) {
        this.imageRepository = imageRepository;
        this.imageStorage = imageStorage;
    }

    @Transactional
    public int cleanupExpiredImages() {
        OffsetDateTime cutoff =
                OffsetDateTime.now(ZoneOffset.UTC)
                        .minusHours(EXPIRATION_HOURS);

        List<ReviewImage> images =
                imageRepository.findExpiredForCleanup(cutoff);

        int deletedCount = 0;

        for (ReviewImage image : images) {
            if (!deleteFromStorage(image.getImageUrl())) {
                continue;
            }

            imageRepository.delete(image);
            deletedCount++;
        }

        return deletedCount;
    }

    private boolean deleteFromStorage(String imageUrl) {
        RuntimeException lastException = null;

        for (int attempt = 1;
             attempt <= MAX_DELETE_ATTEMPTS;
             attempt++) {
            try {
                imageStorage.delete(imageUrl);
                return true;
            } catch (RuntimeException exception) {
                lastException = exception;

                log.warn(
                        "만료 이미지 삭제 실패 ({}/{}): {}",
                        attempt,
                        MAX_DELETE_ATTEMPTS,
                        imageUrl
                );
            }
        }

        log.error(
                "재시도 후에도 만료 이미지를 삭제하지 못했습니다: {}",
                imageUrl,
                lastException
        );

        return false;
    }
}