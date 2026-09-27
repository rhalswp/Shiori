package com.shiori.review.service;

import com.shiori.review.repository.ImageCleanupTaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ImageCleanupTaskServiceTest {

    @Mock
    private ImageCleanupTaskRepository taskRepository;

    private ImageCleanupTaskService taskService;

    @BeforeEach
    void setUp() {
        taskService = new ImageCleanupTaskService(
                taskRepository
        );
    }

    @Test
    void recordsPendingDeletion() {
        String imageUrl =
                "https://example.com/reviews/pending.jpg";

        taskService.enqueuePending(imageUrl);

        verify(taskRepository).enqueue(
                imageUrl,
                "Pending image deletion"
        );
    }

    @Test
    void recordsFailedCleanup() {
        String imageUrl =
                "https://example.com/reviews/orphan.jpg";

        RuntimeException exception =
                new IllegalStateException(
                        "delete failed"
                );

        taskService.enqueue(
                imageUrl,
                exception
        );

        verify(taskRepository).enqueue(
                imageUrl,
                "IllegalStateException: delete failed"
        );
    }
}