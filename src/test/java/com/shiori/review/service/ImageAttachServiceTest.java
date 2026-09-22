package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewImage;
import com.shiori.review.repository.ReviewImageRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ImageAttachServiceTest {

    @Mock
    private ReviewImageRepository imageRepository;

    private ImageAttachService imageService;

    @BeforeEach
    void setUp() {
        imageService = new ImageAttachService(
                imageRepository
        );
    }

    @Test
    void attachesOneAsThumbnail() {
        User user = createUser();
        Review review = Review.draft(user);
        ReviewImage image = createImage(user, 10L);

        when(imageRepository
                .findByIdAndUserIdAndReviewIsNull(
                        10L,
                        1L
                ))
                .thenReturn(Optional.of(image));

        imageService.attach(
                1L,
                review,
                List.of(10L),
                null
        );

        assertEquals(review, image.getReview());
        assertEquals(0, image.getDisplayOrder());
        assertTrue(image.isThumbnail());
    }

    @Test
    void attachesInOrder() {
        User user = createUser();
        Review review = Review.draft(user);

        ReviewImage first = createImage(user, 10L);
        ReviewImage second = createImage(user, 11L);

        when(imageRepository
                .findByIdAndUserIdAndReviewIsNull(
                        10L,
                        1L
                ))
                .thenReturn(Optional.of(first));

        when(imageRepository
                .findByIdAndUserIdAndReviewIsNull(
                        11L,
                        1L
                ))
                .thenReturn(Optional.of(second));

        imageService.attach(
                1L,
                review,
                List.of(10L, 11L),
                11L
        );

        assertEquals(0, first.getDisplayOrder());
        assertFalse(first.isThumbnail());

        assertEquals(1, second.getDisplayOrder());
        assertTrue(second.isThumbnail());
    }

    @Test
    void rejectsMissingThumbnail() {
        Review review = Review.draft(createUser());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> imageService.attach(
                        1L,
                        review,
                        List.of(10L, 11L),
                        null
                )
        );

        assertInvalidImages(
                exception,
                "이미지가 여러 장이면 대표 이미지를 선택해 주세요."
        );
    }

    @Test
    void rejectsUnknownThumbnail() {
        Review review = Review.draft(createUser());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> imageService.attach(
                        1L,
                        review,
                        List.of(10L, 11L),
                        12L
                )
        );

        assertInvalidImages(
                exception,
                "대표 이미지는 등록할 이미지 중에서 선택해 주세요."
        );
    }

    @Test
    void rejectsDuplicateImages() {
        Review review = Review.draft(createUser());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> imageService.attach(
                        1L,
                        review,
                        List.of(10L, 10L),
                        10L
                )
        );

        assertInvalidImages(
                exception,
                "중복된 이미지가 포함되어 있습니다."
        );
    }

    @Test
    void rejectsInvalidImageId() {
        Review review = Review.draft(createUser());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> imageService.attach(
                        1L,
                        review,
                        List.of(0L),
                        null
                )
        );

        assertInvalidImages(
                exception,
                "올바른 이미지 ID를 입력해 주세요."
        );
    }

    @Test
    void rejectsUnavailableImage() {
        Review review = Review.draft(createUser());

        when(imageRepository
                .findByIdAndUserIdAndReviewIsNull(
                        10L,
                        1L
                ))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> imageService.attach(
                        1L,
                        review,
                        List.of(10L),
                        null
                )
        );

        assertInvalidImages(
                exception,
                "사용할 수 없는 이미지가 포함되어 있습니다."
        );
    }

    private ReviewImage createImage(
            User user,
            Long id
    ) {
        ReviewImage image = ReviewImage.uploaded(
                user,
                "https://s3.example/reviews/" + id + ".jpg"
        );

        setImageId(image, id);
        return image;
    }

    private User createUser() {
        return User.createLocal(
                "image-attach@example.com",
                "encoded-password",
                "image-attach",
                (short) 2000,
                Gender.NONE,
                5
        );
    }

    private void assertInvalidImages(
            BusinessException exception,
            String message
    ) {
        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );
        assertEquals(
                message,
                exception.getFields().get("imageIds")
        );
    }
    @Test
    void allowsNoImages() {
        Review review = Review.draft(createUser());

        imageService.attach(
                1L,
                review,
                null,
                null
        );

        verifyNoInteractions(imageRepository);
    }

    @Test
    void rejectsThumbnailWithoutImages() {
        Review review = Review.draft(createUser());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> imageService.attach(
                        1L,
                        review,
                        null,
                        10L
                )
        );

        assertInvalidImages(
                exception,
                "등록된 이미지가 없어 대표 이미지를 선택할 수 없습니다."
        );
    }

    @Test
    void rejectsOverTenImages() {
        Review review = Review.draft(createUser());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> imageService.attach(
                        1L,
                        review,
                        Collections.nCopies(11, 10L),
                        10L
                )
        );

        assertInvalidImages(
                exception,
                "이미지는 최대 10장까지 등록할 수 있습니다."
        );
    }

    private void setImageId(
            ReviewImage image,
            Long id
    ) {
        try {
            var field =
                    ReviewImage.class.getDeclaredField("id");

            field.setAccessible(true);
            field.set(image, id);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

}