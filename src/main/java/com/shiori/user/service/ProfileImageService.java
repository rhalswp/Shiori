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
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class ProfileImageService {

    private static final long MAX_IMAGE_SIZE =
            5L * 1024L * 1024L;

    private static final Set<String> ALLOWED_CONTENT_TYPES =
            Set.of(
                    "image/jpeg",
                    "image/png",
                    "image/webp"
            );

    private final UserRepository userRepository;
    private final ImageStorage imageStorage;
    private final ImageContentValidator imageContentValidator;
    private final ImageCleanupTaskService cleanupTaskService;
    private final ImageDeletionRetryService retryService;
    private final ApplicationEventPublisher eventPublisher;

    public ProfileImageService(
            UserRepository userRepository,
            ImageStorage imageStorage,
            ImageContentValidator imageContentValidator,
            ImageCleanupTaskService cleanupTaskService,
            ImageDeletionRetryService retryService,
            ApplicationEventPublisher eventPublisher
    ) {
        this.userRepository = userRepository;
        this.imageStorage = imageStorage;
        this.imageContentValidator = imageContentValidator;
        this.cleanupTaskService = cleanupTaskService;
        this.retryService = retryService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public ProfileImageResponse update(
            Long userId,
            MultipartFile file
    ) {
        validate(file);

        User user = findActiveUser(userId);
        String oldImageUrl = user.getProfileImageUrl();

        String newImageUrl = imageStorage.upload(
                file,
                ImageDirectory.PROFILE
        );

        AtomicBoolean cleanupStarted =
                new AtomicBoolean(false);

        registerRollbackCleanup(
                newImageUrl,
                cleanupStarted
        );

        try {
            user.updateProfileImage(newImageUrl);
            userRepository.flush();

            scheduleOldImageDeletion(oldImageUrl);

            eventPublisher.publishEvent(
                    new UserSearchIndexChangedEvent(userId)
            );

            return new ProfileImageResponse(newImageUrl);
        } catch (RuntimeException exception) {
            cleanupOnce(
                    newImageUrl,
                    cleanupStarted,
                    exception
            );

            throw exception;
        }
    }

    private User findActiveUser(Long userId) {
        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );

        if (user.getDeletedAt() != null) {
            throw new BusinessException(
                    ErrorCode.USER_NOT_FOUND
            );
        }

        return user;
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw invalidFile(
                    "프로필 이미지를 선택해 주세요."
            );
        }

        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw invalidFile(
                    "프로필 이미지는 5MB 이하여야 합니다."
            );
        }

        String contentType = file.getContentType();

        if (contentType == null
                || !ALLOWED_CONTENT_TYPES.contains(
                contentType
        )) {
            throw invalidFile(
                    "jpg, jpeg, png, webp 이미지만 업로드할 수 있습니다."
            );
        }

        if (!imageContentValidator.isValidImageContent(
                file
        )) {
            throw invalidFile(
                    "손상되었거나 올바르지 않은 이미지 파일입니다."
            );
        }
    }

    private BusinessException invalidFile(
            String message
    ) {
        return new BusinessException(
                ErrorCode.INVALID_INPUT,
                Map.of("file", message)
        );
    }

    private void scheduleOldImageDeletion(
            String oldImageUrl
    ) {
        if (!imageStorage.isManaged(oldImageUrl)) {
            return;
        }

        cleanupTaskService.enqueuePending(oldImageUrl);

        if (!TransactionSynchronizationManager
                .isSynchronizationActive()) {
            return;
        }

        TransactionSynchronizationManager
                .registerSynchronization(
                        new TransactionSynchronization() {
                            @Override
                            public void afterCommit() {
                                retryService.retryNow(
                                        oldImageUrl
                                );
                            }
                        }
                );
    }

    private void registerRollbackCleanup(
            String newImageUrl,
            AtomicBoolean cleanupStarted
    ) {
        if (!TransactionSynchronizationManager
                .isSynchronizationActive()) {
            return;
        }

        TransactionSynchronizationManager
                .registerSynchronization(
                        new TransactionSynchronization() {
                            @Override
                            public void afterCompletion(
                                    int status
                            ) {
                                if (status ==
                                        TransactionSynchronization
                                                .STATUS_ROLLED_BACK) {
                                    cleanupOnce(
                                            newImageUrl,
                                            cleanupStarted,
                                            null
                                    );
                                }
                            }
                        }
                );
    }

    private void cleanupOnce(
            String imageUrl,
            AtomicBoolean cleanupStarted,
            RuntimeException originalException
    ) {
        if (!cleanupStarted.compareAndSet(
                false,
                true
        )) {
            return;
        }

        try {
            imageStorage.delete(imageUrl);
        } catch (RuntimeException cleanupException) {
            try {
                cleanupTaskService.enqueue(
                        imageUrl,
                        cleanupException
                );
            } catch (RuntimeException enqueueException) {
                cleanupException.addSuppressed(
                        enqueueException
                );
            }

            if (originalException != null) {
                originalException.addSuppressed(
                        cleanupException
                );
            }
        }
    }
}