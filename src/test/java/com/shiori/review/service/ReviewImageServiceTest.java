package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.ReviewImage;
import com.shiori.review.repository.ReviewImageRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewImageServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ReviewImageRepository imageRepository;

    private ReviewImageService imageService;

    @BeforeEach
    void setUp() {
        imageService = new ReviewImageService(
                userRepository,
                imageRepository
        );
    }

    @Test
    void registersUploadedImage() {
        User user = createUser();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(imageRepository.save(any(ReviewImage.class)))
                .thenAnswer(invocation -> {
                    ReviewImage image = invocation.getArgument(0);
                    setImageId(image, 10L);
                    return image;
                });

        Long imageId = imageService.registerUploadedImage(
                1L,
                " https://example.com/review-image.jpg "
        );

        assertEquals(10L, imageId);
        verify(imageRepository).save(any(ReviewImage.class));
    }

    @Test
    void rejectsUnknownUser() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> imageService.registerUploadedImage(
                        1L,
                        "https://example.com/review-image.jpg"
                )
        );

        assertEquals(
                ErrorCode.UNAUTHORIZED,
                exception.getErrorCode()
        );
        verify(imageRepository, never()).save(any());
    }

    @Test
    void rejectsBlankImageUrl() {
        User user = createUser();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> imageService.registerUploadedImage(1L, " ")
        );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );
        assertEquals(
                "이미지 주소가 필요합니다.",
                exception.getFields().get("imageUrl")
        );
        verify(imageRepository, never()).save(any());
    }

    private User createUser() {
        return User.createLocal(
                "image-service@example.com",
                "encoded-password",
                "image-service",
                (short) 2000,
                Gender.NONE,
                5
        );
    }

    private void setImageId(ReviewImage image, Long id) {
        try {
            var field = ReviewImage.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(image, id);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}