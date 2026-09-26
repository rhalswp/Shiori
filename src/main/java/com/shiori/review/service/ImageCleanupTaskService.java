package com.shiori.review.service;

import com.shiori.review.repository.ImageCleanupTaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ImageCleanupTaskService {

    private static final int MAX_ERROR_LENGTH = 500;
    private static final String PENDING_DELETION =
            "Pending image deletion";

    private final ImageCleanupTaskRepository taskRepository;

    public ImageCleanupTaskService(
            ImageCleanupTaskRepository taskRepository
    ) {
        this.taskRepository = taskRepository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueuePending(String imageUrl) {
        taskRepository.enqueue(
                imageUrl,
                PENDING_DELETION
        );
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void enqueue(
            String imageUrl,
            RuntimeException exception
    ) {
        taskRepository.enqueue(
                imageUrl,
                errorMessage(exception)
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