package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.storage.ImageStorage;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewImage;
import com.shiori.review.repository.ReviewImageRepository;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewImageDeleteServiceTest {

    @Mock
    private ReviewImageRepository imageRepository;

    @Mock
    private ImageStorage imageStorage;

    @Mock
    private ImageCleanupTaskService cleanupTaskService;

    @Mock
    private ReviewImage image;

    @Mock
    private User user;

    @Mock
    private Review review;

    private ReviewImageDeleteService deleteService;

    @BeforeEach
    void setUp() {
        deleteService = new ReviewImageDeleteService(
                imageRepository,
                imageStorage,
                cleanupTaskService
        );

        TransactionSynchronizationManager.initSynchronization();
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
    void deletesOwnedImage() {
        String imageUrl =
                "https://s3.example/reviews/delete.jpg";

        mockOwnedImage(imageUrl);

        deleteService.delete(1L, 11L);

        verify(imageRepository).delete(image);
        verify(
                imageStorage,
                never()
        ).delete(imageUrl);

        completeCommit();

        verify(imageStorage).delete(imageUrl);
    }

    @Test
    void rejectsMissingImage() {
        when(imageRepository.findForDelete(11L))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> deleteService.delete(1L, 11L)
        );

        assertEquals(
                ErrorCode.REVIEW_IMAGE_NOT_FOUND,
                exception.getErrorCode()
        );

        verify(
                imageRepository,
                never()
        ).delete(image);
    }

    @Test
    void rejectsOtherUsersImage() {
        when(imageRepository.findForDelete(11L))
                .thenReturn(Optional.of(image));
        when(image.getUser())
                .thenReturn(user);
        when(user.getId())
                .thenReturn(2L);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> deleteService.delete(1L, 11L)
        );

        assertEquals(
                ErrorCode.FORBIDDEN,
                exception.getErrorCode()
        );

        verify(
                imageRepository,
                never()
        ).delete(image);
    }

    @Test
    void rejectsAttachedImage() {
        when(imageRepository.findForDelete(11L))
                .thenReturn(Optional.of(image));
        when(image.getUser())
                .thenReturn(user);
        when(user.getId())
                .thenReturn(1L);
        when(image.getReview())
                .thenReturn(review);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> deleteService.delete(1L, 11L)
        );

        assertEquals(
                ErrorCode.REVIEW_IMAGE_NOT_FOUND,
                exception.getErrorCode()
        );

        verify(
                imageRepository,
                never()
        ).delete(image);
    }

    @Test
    void queuesFailedDeletion() {
        String imageUrl =
                "https://s3.example/reviews/failed.jpg";

        mockOwnedImage(imageUrl);

        IllegalStateException failure =
                new IllegalStateException(
                        "S3 delete failed"
                );

        doThrow(failure)
                .when(imageStorage)
                .delete(imageUrl);

        deleteService.delete(1L, 11L);
        completeCommit();

        verify(cleanupTaskService).enqueue(
                imageUrl,
                failure
        );
    }

    private void mockOwnedImage(String imageUrl) {
        when(imageRepository.findForDelete(11L))
                .thenReturn(Optional.of(image));
        when(image.getUser())
                .thenReturn(user);
        when(user.getId())
                .thenReturn(1L);
        when(image.getImageUrl())
                .thenReturn(imageUrl);
    }

    private void completeCommit() {
        List<TransactionSynchronization> synchronizations =
                TransactionSynchronizationManager
                        .getSynchronizations();

        synchronizations.forEach(
                TransactionSynchronization::afterCommit
        );
    }
}