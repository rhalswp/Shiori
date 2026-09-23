package com.shiori.review.service;

import com.shiori.global.storage.ImageStorage;
import com.shiori.review.entity.ReviewImage;
import com.shiori.review.repository.ReviewImageRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewImageCleanupServiceTest {

    @Mock
    private ReviewImageRepository imageRepository;

    @Mock
    private ImageStorage imageStorage;

    private ReviewImageCleanupService cleanupService;

    @BeforeEach
    void setUp() {
        cleanupService = new ReviewImageCleanupService(
                imageRepository,
                imageStorage
        );
    }

    @Test
    void cleansExpiredImages() {
        ReviewImage first = image(
                "https://s3.example/reviews/first.jpg"
        );
        ReviewImage second = image(
                "https://s3.example/reviews/second.jpg"
        );

        when(imageRepository.findExpiredForCleanup(
                any(OffsetDateTime.class)
        )).thenReturn(List.of(first, second));

        int deletedCount =
                cleanupService.cleanupExpiredImages();

        assertEquals(2, deletedCount);

        verify(imageStorage).delete(first.getImageUrl());
        verify(imageStorage).delete(second.getImageUrl());
        verify(imageRepository).delete(first);
        verify(imageRepository).delete(second);
    }

    @Test
    void keepsImageWhenDeleteFails() {
        ReviewImage image = image(
                "https://s3.example/reviews/failed.jpg"
        );

        when(imageRepository.findExpiredForCleanup(
                any(OffsetDateTime.class)
        )).thenReturn(List.of(image));

        doThrow(new IllegalStateException("delete failed"))
                .when(imageStorage)
                .delete(image.getImageUrl());

        int deletedCount =
                cleanupService.cleanupExpiredImages();

        assertEquals(0, deletedCount);

        verify(
                imageStorage,
                times(3)
        ).delete(image.getImageUrl());

        verify(
                imageRepository,
                never()
        ).delete(image);
    }

    @Test
    void retriesThenDeletesImage() {
        ReviewImage image = image(
                "https://s3.example/reviews/retry.jpg"
        );

        when(imageRepository.findExpiredForCleanup(
                any(OffsetDateTime.class)
        )).thenReturn(List.of(image));

        doThrow(new IllegalStateException("delete failed"))
                .doNothing()
                .when(imageStorage)
                .delete(image.getImageUrl());

        int deletedCount =
                cleanupService.cleanupExpiredImages();

        assertEquals(1, deletedCount);

        verify(
                imageStorage,
                times(2)
        ).delete(image.getImageUrl());

        verify(imageRepository).delete(image);
    }

    private ReviewImage image(String imageUrl) {
        User user = User.createLocal(
                "cleanup@example.com",
                "encoded-password",
                "cleanup-user",
                (short) 2000,
                Gender.NONE,
                5
        );

        return ReviewImage.uploaded(
                user,
                imageUrl
        );
    }
}