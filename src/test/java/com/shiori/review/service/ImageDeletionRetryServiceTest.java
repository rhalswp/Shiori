package com.shiori.review.service;

import com.shiori.global.storage.ImageStorage;
import com.shiori.review.entity.ImageCleanupTask;
import com.shiori.review.repository.ImageCleanupTaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImageDeletionRetryServiceTest {

    @Mock
    private ImageCleanupTaskRepository taskRepository;

    @Mock
    private ImageStorage imageStorage;

    @Mock
    private ImageCleanupTask task;

    private ImageDeletionRetryService retryService;

    @BeforeEach
    void setUp() {
        retryService = new ImageDeletionRetryService(
                taskRepository,
                imageStorage
        );
    }

    @Test
    void deletesTaskNow() {
        String imageUrl =
                "https://example.com/reviews/pending.jpg";

        when(taskRepository.findByImageUrlForUpdate(
                imageUrl
        )).thenReturn(Optional.of(task));

        when(task.getImageUrl())
                .thenReturn(imageUrl);

        retryService.retryNow(imageUrl);

        verify(imageStorage).delete(imageUrl);
        verify(taskRepository).delete(task);
    }

    @Test
    void keepsFailedTask() {
        String imageUrl =
                "https://example.com/reviews/pending.jpg";

        when(taskRepository.findByImageUrlForUpdate(
                imageUrl
        )).thenReturn(Optional.of(task));

        when(task.getImageUrl())
                .thenReturn(imageUrl);

        when(task.getAttemptCount())
                .thenReturn(0);

        doThrow(new IllegalStateException("delete failed"))
                .when(imageStorage)
                .delete(imageUrl);

        retryService.retryNow(imageUrl);

        verify(task).reschedule(
                org.mockito.ArgumentMatchers.eq(
                        "IllegalStateException: delete failed"
                ),
                any(OffsetDateTime.class)
        );

        verify(
                taskRepository,
                never()
        ).delete(task);
    }

    @Test
    void deletesPendingTask() {
        String imageUrl =
                "https://example.com/reviews/orphan.jpg";

        when(taskRepository.findPendingForUpdate(
                any(OffsetDateTime.class)
        )).thenReturn(List.of(task));

        when(task.getImageUrl())
                .thenReturn(imageUrl);

        int deletedCount =
                retryService.retryFailedDeletions();

        assertEquals(1, deletedCount);

        verify(imageStorage).delete(imageUrl);
        verify(taskRepository).delete(task);
    }

    @Test
    void reschedulesFailedTask() {
        String imageUrl =
                "https://example.com/reviews/orphan.jpg";

        when(taskRepository.findPendingForUpdate(
                any(OffsetDateTime.class)
        )).thenReturn(List.of(task));

        when(task.getImageUrl())
                .thenReturn(imageUrl);

        when(task.getAttemptCount())
                .thenReturn(0);

        doThrow(new IllegalStateException("delete failed"))
                .when(imageStorage)
                .delete(imageUrl);

        int deletedCount =
                retryService.retryFailedDeletions();

        assertEquals(0, deletedCount);

        verify(task).reschedule(
                org.mockito.ArgumentMatchers.eq(
                        "IllegalStateException: delete failed"
                ),
                any(OffsetDateTime.class)
        );

        verify(
                taskRepository,
                never()
        ).delete(task);
    }
}