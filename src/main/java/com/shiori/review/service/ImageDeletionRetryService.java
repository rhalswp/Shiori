package com.shiori.review.service;

import com.shiori.global.storage.ImageStorage;
import com.shiori.review.entity.ImageCleanupTask;
import com.shiori.review.repository.ImageCleanupTaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class ImageDeletionRetryService {

    private static final Logger log =
            LoggerFactory.getLogger(
                    ImageDeletionRetryService.class
            );

    private static final int MAX_ERROR_LENGTH = 500;
    private static final long MAX_DELAY_HOURS = 24;

    private final ImageCleanupTaskRepository taskRepository;
    private final ImageStorage imageStorage;

    public ImageDeletionRetryService(
            ImageCleanupTaskRepository taskRepository,
            ImageStorage imageStorage
    ) {
        this.taskRepository = taskRepository;
        this.imageStorage = imageStorage;
    }

    @Transactional(
            propagation = Propagation.REQUIRES_NEW
    )
    public void retryNow(String imageUrl) {
        taskRepository.findByImageUrlForUpdate(
                imageUrl
        ).ifPresent(task ->
                deleteTask(
                        task,
                        OffsetDateTime.now(ZoneOffset.UTC)
                )
        );
    }

    @Transactional
    public int retryFailedDeletions() {
        OffsetDateTime now =
                OffsetDateTime.now(ZoneOffset.UTC);

        List<ImageCleanupTask> tasks =
                taskRepository.findPendingForUpdate(now);

        int deletedCount = 0;

        for (ImageCleanupTask task : tasks) {
            if (deleteTask(task, now)) {
                deletedCount++;
            }
        }

        return deletedCount;
    }

    private boolean deleteTask(
            ImageCleanupTask task,
            OffsetDateTime now
    ) {
        try {
            imageStorage.delete(task.getImageUrl());
            taskRepository.delete(task);
            return true;
        } catch (RuntimeException exception) {
            reschedule(
                    task,
                    exception,
                    now
            );
            return false;
        }
    }

    private void reschedule(
            ImageCleanupTask task,
            RuntimeException exception,
            OffsetDateTime now
    ) {
        long delayHours = retryDelayHours(
                task.getAttemptCount()
        );

        task.reschedule(
                errorMessage(exception),
                now.plusHours(delayHours)
        );

        log.warn(
                "S3 이미지 삭제 재시도 실패. "
                        + "다음 재시도까지 {}시간: {}",
                delayHours,
                task.getImageUrl()
        );
    }

    private long retryDelayHours(int attemptCount) {
        int exponent = Math.min(
                attemptCount,
                5
        );

        long delayHours = 1L << exponent;

        return Math.min(
                delayHours,
                MAX_DELAY_HOURS
        );
    }

    private String errorMessage(
            RuntimeException exception
    ) {
        String message =
                exception.getClass().getSimpleName()
                        + ": "
                        + exception.getMessage();

        if (message.length() <= MAX_ERROR_LENGTH) {
            return message;
        }

        return message.substring(
                0,
                MAX_ERROR_LENGTH
        );
    }
}