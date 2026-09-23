package com.shiori.review.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReviewImageCleanupScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(
                    ReviewImageCleanupScheduler.class
            );

    private final ReviewImageCleanupService cleanupService;
    private final ImageDeletionRetryService retryService;

    public ReviewImageCleanupScheduler(
            ReviewImageCleanupService cleanupService,
            ImageDeletionRetryService retryService
    ) {
        this.cleanupService = cleanupService;
        this.retryService = retryService;
    }

    @Scheduled(
            cron = "${shiori.review-image.cleanup-cron}",
            zone = "UTC"
    )
    public void cleanup() {
        int retriedCount =
                retryService.retryFailedDeletions();

        int expiredCount =
                cleanupService.cleanupExpiredImages();

        if (retriedCount > 0 || expiredCount > 0) {
            log.info(
                    "리뷰 이미지 정리 완료. "
                            + "재시도 성공: {}, 만료 이미지 삭제: {}",
                    retriedCount,
                    expiredCount
            );
        }
    }
}