package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.storage.ImageContentValidator;
import com.shiori.global.storage.ImageStorage;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewImageServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ReviewImageRepository imageRepository;

    @Mock
    private ImageStorage imageStorage;

    @Mock
    private ImageContentValidator imageContentValidator;

    @Mock
    private ImageCleanupTaskService cleanupTaskService;

    private ReviewImageService imageService;

    @BeforeEach
    void setUp() {
        imageService = new ReviewImageService(
                userRepository,
                imageRepository,
                imageStorage,
                imageContentValidator,
                cleanupTaskService
        );
    }

    @Test
    void uploadsAndSavesImages() {
        User user = createUser();

        MultipartFile first = image(
                "first.jpg",
                "image/jpeg",
                "first"
        );
        MultipartFile second = image(
                "second.png",
                "image/png",
                "second"
        );

        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));

        when(imageContentValidator.isValid(first))
                .thenReturn(true);
        when(imageContentValidator.isValid(second))
                .thenReturn(true);

        when(imageStorage.upload(first))
                .thenReturn(
                        "https://s3.example/reviews/first.jpg"
                );
        when(imageStorage.upload(second))
                .thenReturn(
                        "https://s3.example/reviews/second.png"
                );

        AtomicLong sequence = new AtomicLong(10L);

        when(imageRepository.save(any(ReviewImage.class)))
                .thenAnswer(invocation -> {
                    ReviewImage image =
                            invocation.getArgument(0);

                    setImageId(
                            image,
                            sequence.getAndIncrement()
                    );
                    return image;
                });

        List<ImageUploadResult> result =
                imageService.uploadImages(
                        1L,
                        List.of(first, second)
                );

        assertEquals(2, result.size());
        assertEquals(10L, result.get(0).id());
        assertEquals(
                "https://s3.example/reviews/first.jpg",
                result.get(0).imageUrl()
        );
        assertEquals(11L, result.get(1).id());

        verify(
                imageRepository,
                times(2)
        ).save(any(ReviewImage.class));
        verify(imageRepository).flush();
    }

    @Test
    void rejectsEmptyFiles() {
        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(createUser()));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> imageService.uploadImages(
                        1L,
                        Collections.emptyList()
                )
        );

        assertInvalidFiles(
                exception,
                "업로드할 이미지를 선택해 주세요."
        );
        verify(imageStorage, never()).upload(any());
    }

    @Test
    void rejectsOverTenImages() {
        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(createUser()));

        List<MultipartFile> files = Collections.nCopies(
                11,
                image(
                        "review.jpg",
                        "image/jpeg",
                        "image"
                )
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> imageService.uploadImages(1L, files)
        );

        assertInvalidFiles(
                exception,
                "이미지는 최대 10장까지 업로드할 수 있습니다."
        );
        verify(imageStorage, never()).upload(any());
    }

    @Test
    void rejectsOversizedImage() {
        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(createUser()));

        MultipartFile file = new MockMultipartFile(
                "files",
                "large.png",
                "image/png",
                new byte[(5 * 1024 * 1024) + 1]
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> imageService.uploadImages(
                        1L,
                        List.of(file)
                )
        );

        assertInvalidFiles(
                exception,
                "이미지 한 장의 크기는 5MB 이하여야 합니다."
        );
        verify(imageStorage, never()).upload(any());
    }

    @Test
    void rejectsUnsupportedType() {
        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(createUser()));

        MultipartFile file = image(
                "review.gif",
                "image/gif",
                "image"
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> imageService.uploadImages(
                        1L,
                        List.of(file)
                )
        );

        assertInvalidFiles(
                exception,
                "jpg, jpeg, png, webp 이미지만 업로드할 수 있습니다."
        );
        verify(imageStorage, never()).upload(any());
    }

    @Test
    void rejectsUnknownUser() {
        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> imageService.uploadImages(
                        1L,
                        List.of(
                                image(
                                        "review.jpg",
                                        "image/jpeg",
                                        "image"
                                )
                        )
                )
        );

        assertEquals(
                ErrorCode.UNAUTHORIZED,
                exception.getErrorCode()
        );
        verify(imageStorage, never()).upload(any());
    }

    @Test
    void rejectsInvalidImageContent() {
        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(createUser()));

        MultipartFile file = image(
                "fake.png",
                "image/png",
                "this is not an image"
        );

        when(imageContentValidator.isValid(file))
                .thenReturn(false);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> imageService.uploadImages(
                        1L,
                        List.of(file)
                )
        );

        assertInvalidFiles(
                exception,
                "손상되었거나 올바르지 않은 이미지 파일입니다."
        );
        verify(imageStorage, never()).upload(any());
    }

    @Test
    void cleansUpWhenUploadFails() {
        User user = createUser();

        MultipartFile first = image(
                "first.jpg",
                "image/jpeg",
                "first"
        );
        MultipartFile second = image(
                "second.png",
                "image/png",
                "second"
        );

        String firstUrl =
                "https://s3.example/reviews/first.jpg";

        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));

        when(imageContentValidator.isValid(first))
                .thenReturn(true);
        when(imageContentValidator.isValid(second))
                .thenReturn(true);

        when(imageStorage.upload(first))
                .thenReturn(firstUrl);
        when(imageStorage.upload(second))
                .thenThrow(
                        new IllegalStateException(
                                "S3 upload failed"
                        )
                );

        when(imageRepository.save(any(ReviewImage.class)))
                .thenAnswer(invocation -> {
                    ReviewImage image =
                            invocation.getArgument(0);

                    setImageId(image, 10L);
                    return image;
                });

        assertThrows(
                IllegalStateException.class,
                () -> imageService.uploadImages(
                        1L,
                        List.of(first, second)
                )
        );

        verify(imageStorage).delete(firstUrl);
        verify(imageRepository, never()).flush();
    }

    @Test
    void cleansUpWhenSaveFails() {
        User user = createUser();

        MultipartFile first = image(
                "first.jpg",
                "image/jpeg",
                "first"
        );
        MultipartFile second = image(
                "second.png",
                "image/png",
                "second"
        );

        String firstUrl =
                "https://s3.example/reviews/first.jpg";
        String secondUrl =
                "https://s3.example/reviews/second.png";

        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));

        when(imageContentValidator.isValid(first))
                .thenReturn(true);
        when(imageContentValidator.isValid(second))
                .thenReturn(true);

        when(imageStorage.upload(first))
                .thenReturn(firstUrl);
        when(imageStorage.upload(second))
                .thenReturn(secondUrl);

        when(imageRepository.save(any(ReviewImage.class)))
                .thenAnswer(invocation -> {
                    ReviewImage image =
                            invocation.getArgument(0);

                    if (secondUrl.equals(image.getImageUrl())) {
                        throw new IllegalStateException(
                                "Database save failed"
                        );
                    }

                    setImageId(image, 10L);
                    return image;
                });

        assertThrows(
                IllegalStateException.class,
                () -> imageService.uploadImages(
                        1L,
                        List.of(first, second)
                )
        );

        verify(imageStorage).delete(firstUrl);
        verify(imageStorage).delete(secondUrl);
        verify(imageRepository, never()).flush();
    }
    @Test
    void cleansUpAfterRollback() {
        User user = createUser();
        MultipartFile file = image(
                "review.jpg",
                "image/jpeg",
                "image"
        );
        String imageUrl =
                "https://s3.example/reviews/review.jpg";

        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));
        when(imageContentValidator.isValid(file))
                .thenReturn(true);
        when(imageStorage.upload(file))
                .thenReturn(imageUrl);
        when(imageRepository.save(any(ReviewImage.class)))
                .thenAnswer(invocation -> {
                    ReviewImage image = invocation.getArgument(0);
                    setImageId(image, 10L);
                    return image;
                });

        TransactionSynchronizationManager
                .initSynchronization();

        try {
            imageService.uploadImages(
                    1L,
                    List.of(file)
            );

            verify(imageStorage, never())
                    .delete(imageUrl);

            for (TransactionSynchronization synchronization
                    : TransactionSynchronizationManager
                    .getSynchronizations()) {
                synchronization.afterCompletion(
                        TransactionSynchronization.STATUS_ROLLED_BACK
                );
            }

            verify(imageStorage).delete(imageUrl);
        } finally {
            TransactionSynchronizationManager
                    .clearSynchronization();
        }
    }
    @Test
    void retriesFailedCleanup() {
        User user = createUser();
        MultipartFile file = image(
                "review.jpg",
                "image/jpeg",
                "image"
        );
        String imageUrl =
                "https://s3.example/reviews/review.jpg";

        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));
        when(imageContentValidator.isValid(file))
                .thenReturn(true);
        when(imageStorage.upload(file))
                .thenReturn(imageUrl);
        when(imageRepository.save(any(ReviewImage.class)))
                .thenThrow(
                        new IllegalStateException(
                                "Database save failed"
                        )
                );

        doThrow(new IllegalStateException("delete failed"))
                .doThrow(new IllegalStateException("delete failed"))
                .doNothing()
                .when(imageStorage)
                .delete(imageUrl);

        assertThrows(
                IllegalStateException.class,
                () -> imageService.uploadImages(
                        1L,
                        List.of(file)
                )
        );

        verify(imageStorage, times(3))
                .delete(imageUrl);
    }
    @Test
    void rejectsUnattachedImageOverflow() {
        User user = createUser();
        MultipartFile file = image(
                "review.jpg",
                "image/jpeg",
                "image"
        );

        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));
        when(imageContentValidator.isValid(file))
                .thenReturn(true);
        when(imageRepository
                .countByUserIdAndReviewIsNull(1L))
                .thenReturn(8L);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> imageService.uploadImages(
                        1L,
                        List.of(file, file, file)
                )
        );

        assertInvalidFiles(
                exception,
                "연결되지 않은 이미지는 최대 10장까지 보관할 수 있습니다."
        );
        verify(imageStorage, never()).upload(any());
    }

    @Test
    void recordsFailedCleanup() {
        User user = createUser();

        MultipartFile file = image(
                "review.jpg",
                "image/jpeg",
                "image"
        );

        String imageUrl =
                "https://s3.example/reviews/review.jpg";

        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));

        when(imageContentValidator.isValid(file))
                .thenReturn(true);

        when(imageStorage.upload(file))
                .thenReturn(imageUrl);

        when(imageRepository.save(
                any(ReviewImage.class)
        )).thenThrow(
                new IllegalStateException(
                        "Database save failed"
                )
        );

        doThrow(new IllegalStateException("delete failed"))
                .when(imageStorage)
                .delete(imageUrl);

        assertThrows(
                IllegalStateException.class,
                () -> imageService.uploadImages(
                        1L,
                        List.of(file)
                )
        );

        verify(
                imageStorage,
                times(3)
        ).delete(imageUrl);

        verify(cleanupTaskService).enqueue(
                org.mockito.ArgumentMatchers.eq(imageUrl),
                any(RuntimeException.class)
        );
    }

    private MockMultipartFile image(
            String filename,
            String contentType,
            String content
    ) {
        return new MockMultipartFile(
                "files",
                filename,
                contentType,
                content.getBytes()
        );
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

    private void assertInvalidFiles(
            BusinessException exception,
            String message
    ) {
        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );
        assertEquals(
                message,
                exception.getFields().get("files")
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