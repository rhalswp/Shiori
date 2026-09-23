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

    public ReviewImageCleanupScheduler(
            ReviewImageCleanupService cleanupService
    ) {
        this.cleanupService = cleanupService;
    }

    @Scheduled(
            cron = "${shiori.review-image.cleanup-cron}",
            zone = "UTC"
    )
    public void cleanup() {
        int deletedCount =
                cleanupService.cleanupExpiredImages();

        if (deletedCount > 0) {
            log.info(
                    "만료된 미연결 리뷰 이미지 {}개를 정리했습니다.",
                    deletedCount
            );
        }
    }
}