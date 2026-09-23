package com.shiori.review.repository;

import com.shiori.review.entity.ImageCleanupTask;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ImageCleanupTaskRepositoryTest {

    private final ImageCleanupTaskRepository taskRepository;

    @Autowired
    ImageCleanupTaskRepositoryTest(
            ImageCleanupTaskRepository taskRepository
    ) {
        this.taskRepository = taskRepository;
    }

    @Test
    void recordsCleanupTaskOnce() {
        String imageUrl =
                "https://example.com/reviews/orphan.jpg";

        taskRepository.enqueue(
                imageUrl,
                "first failure"
        );

        taskRepository.enqueue(
                imageUrl,
                "second failure"
        );

        assertEquals(1, taskRepository.count());

        ImageCleanupTask task =
                taskRepository.findByImageUrl(imageUrl)
                        .orElseThrow();

        assertTrue(task.getId() != null);
        assertEquals(imageUrl, task.getImageUrl());
        assertEquals(0, task.getAttemptCount());
        assertEquals(
                "second failure",
                task.getLastError()
        );
    }
}