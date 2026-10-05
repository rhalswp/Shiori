package com.shiori.user.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.storage.ImageContentValidator;
import com.shiori.global.storage.ImageDirectory;
import com.shiori.global.storage.ImageStorage;
import com.shiori.review.service.ImageCleanupTaskService;
import com.shiori.review.service.ImageDeletionRetryService;
import com.shiori.search.event.UserSearchIndexChangedEvent;
import com.shiori.user.dto.response.ProfileImageResponse;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileImageServiceTest {

    private static final Long USER_ID = 1L;

    private static final String OLD_IMAGE =
            "https://shiori-test"
                    + ".s3.ap-northeast-2.amazonaws.com/"
                    + "profiles/old.jpg";

    private static final String NEW_IMAGE =
            "https://shiori-test"
                    + ".s3.ap-northeast-2.amazonaws.com/"
                    + "profiles/new.png";

    @Mock
    private UserRepository userRepository;

    @Mock
    private ImageStorage imageStorage;

    @Mock
    private ImageContentValidator imageContentValidator;

    @Mock
    private ImageCleanupTaskService cleanupTaskService;

    @Mock
    private ImageDeletionRetryService retryService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private ProfileImageService profileImageService;
    private User user;

    @BeforeEach
    void setUp() {
        profileImageService = new ProfileImageService(
                userRepository,
                imageStorage,
                imageContentValidator,
                cleanupTaskService,
                retryService,
                eventPublisher
        );

        user = User.createLocal(
                "reader@example.com",
                "encoded-password",
                "reader",
                (short) 2000,
                Gender.NONE,
                10
        );

        user.updateProfileImage(OLD_IMAGE);
    }

    @Test
    void updatesProfileImage() {
        MockMultipartFile file = imageFile();

        when(imageContentValidator.isValidImageContent(
                file
        )).thenReturn(true);

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));

        when(imageStorage.upload(
                file,
                ImageDirectory.PROFILE
        )).thenReturn(NEW_IMAGE);

        when(imageStorage.isManaged(OLD_IMAGE))
                .thenReturn(true);

        ProfileImageResponse response =
                profileImageService.update(
                        USER_ID,
                        file
                );

        assertEquals(
                NEW_IMAGE,
                response.profileImageUrl()
        );

        assertEquals(
                NEW_IMAGE,
                user.getProfileImageUrl()
        );

        verify(userRepository).flush();

        verify(cleanupTaskService)
                .enqueuePending(OLD_IMAGE);

        verify(eventPublisher).publishEvent(
                any(UserSearchIndexChangedEvent.class)
        );
    }

    @Test
    void rejectsUnsupportedFormat() {
        MockMultipartFile file =
                new MockMultipartFile(
                        "file",
                        "profile.gif",
                        "image/gif",
                        "image-content".getBytes()
                );

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> profileImageService.update(
                                USER_ID,
                                file
                        )
                );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );

        verify(userRepository, never())
                .findByIdForUpdate(USER_ID);

        verify(imageStorage, never()).upload(
                any(),
                any()
        );
    }

    @Test
    void rejectsMissingContentType() {
        MockMultipartFile file =
                new MockMultipartFile(
                        "file",
                        "profile",
                        null,
                        "image-content".getBytes()
                );

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> profileImageService.update(
                                USER_ID,
                                file
                        )
                );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );

        verify(userRepository, never())
                .findByIdForUpdate(USER_ID);

        verify(imageContentValidator, never())
                .isValidImageContent(file);

        verify(imageStorage, never()).upload(
                any(),
                any()
        );
    }

    @Test
    void rejectsOversizedImage() {
        byte[] content =
                new byte[5 * 1024 * 1024 + 1];

        MockMultipartFile file =
                new MockMultipartFile(
                        "file",
                        "profile.jpg",
                        "image/jpeg",
                        content
                );

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> profileImageService.update(
                                USER_ID,
                                file
                        )
                );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );

        verify(userRepository, never())
                .findByIdForUpdate(USER_ID);
    }

    @Test
    void keepsOldImageWhenUploadFails() {
        MockMultipartFile file = imageFile();

        when(imageContentValidator.isValidImageContent(
                file
        )).thenReturn(true);
        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));

        when(imageStorage.upload(
                file,
                ImageDirectory.PROFILE
        )).thenThrow(
                new IllegalStateException(
                        "upload failed"
                )
        );

        assertThrows(
                IllegalStateException.class,
                () -> profileImageService.update(
                        USER_ID,
                        file
                )
        );

        assertEquals(
                OLD_IMAGE,
                user.getProfileImageUrl()
        );

        verify(cleanupTaskService, never())
                .enqueuePending(OLD_IMAGE);
    }

    @Test
    void deletesNewImageWhenDatabaseFails() {
        MockMultipartFile file = imageFile();

        when(imageContentValidator.isValidImageContent(
                file
        )).thenReturn(true);

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));

        when(imageStorage.upload(
                file,
                ImageDirectory.PROFILE
        )).thenReturn(NEW_IMAGE);

        doThrow(
                new IllegalStateException(
                        "database failed"
                )
        ).when(userRepository).flush();

        assertThrows(
                IllegalStateException.class,
                () -> profileImageService.update(
                        USER_ID,
                        file
                )
        );

        verify(imageStorage).delete(NEW_IMAGE);

        verify(cleanupTaskService, never())
                .enqueuePending(OLD_IMAGE);
    }

    private MockMultipartFile imageFile() {
        return new MockMultipartFile(
                "file",
                "profile.png",
                "image/png",
                "image-content".getBytes()
        );
    }
}