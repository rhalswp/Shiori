package com.shiori.review.service;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewImage;
import com.shiori.review.repository.ReviewImageRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewImageReplaceServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long REVIEW_ID = 10L;

    @Mock
    private ReviewImageRepository imageRepository;

    @Mock
    private ImageCleanupTaskService cleanupTaskService;

    @Mock
    private ImageDeletionRetryService retryService;

    @Mock
    private Review review;

    @Mock
    private ReviewImage oldImage;

    @Mock
    private ReviewImage newImage;

    private ReviewImageReplaceService service;

    @BeforeEach
    void setUp() {
        service = new ReviewImageReplaceService(
                imageRepository,
                cleanupTaskService,
                retryService
        );

        TransactionSynchronizationManager
                .initSynchronization();
    }

    @AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager
                .isSynchronizationActive()) {
            TransactionSynchronizationManager
                    .clearSynchronization();
        }
    }

    @Test
    void replacesImages() {
        when(review.getId()).thenReturn(REVIEW_ID);

        when(oldImage.getId()).thenReturn(1L);
        when(oldImage.getImageUrl())
                .thenReturn("old.jpg");

        when(newImage.getId()).thenReturn(2L);
        when(newImage.getImageUrl())
                .thenReturn("new.jpg");

        when(imageRepository.findAttachedForUpdate(
                REVIEW_ID
        )).thenReturn(List.of(oldImage));

        when(imageRepository.findAvailableForUpdate(
                Set.of(2L),
                USER_ID
        )).thenReturn(List.of(newImage));

        String thumbnailUrl = service.replace(
                USER_ID,
                review,
                List.of(2L),
                null
        );

        assertEquals(
                "new.jpg",
                thumbnailUrl
        );

        verify(newImage).attachTo(
                review,
                0,
                true
        );

        verify(imageRepository).deleteAll(
                List.of(oldImage)
        );

        verify(cleanupTaskService)
                .enqueuePending("old.jpg");

        TransactionSynchronizationManager
                .getSynchronizations()
                .forEach(synchronization ->
                        synchronization.afterCommit()
                );

        verify(retryService).retryNow(
                "old.jpg"
        );
    }

    @Test
    void reordersAttachedImages() {
        when(review.getId()).thenReturn(REVIEW_ID);

        ReviewImage first = oldImage;
        ReviewImage second = newImage;

        when(first.getId()).thenReturn(1L);
        when(second.getId()).thenReturn(2L);
        when(second.getImageUrl())
                .thenReturn("second.jpg");

        when(imageRepository.findAttachedForUpdate(
                REVIEW_ID
        )).thenReturn(
                List.of(first, second)
        );

        String thumbnailUrl = service.replace(
                USER_ID,
                review,
                List.of(2L, 1L),
                2L
        );

        assertEquals(
                "second.jpg",
                thumbnailUrl
        );

        verify(second).updateAttachment(
                review,
                0,
                true
        );

        verify(first).updateAttachment(
                review,
                1,
                false
        );
    }
}