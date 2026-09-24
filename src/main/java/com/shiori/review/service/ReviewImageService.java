package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.storage.ImageContentValidator;
import com.shiori.global.storage.ImageStorage;
import com.shiori.review.entity.ReviewImage;
import com.shiori.review.repository.ReviewImageRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class ReviewImageService {

    private static final Logger log =
            LoggerFactory.getLogger(ReviewImageService.class);

    private static final int MAX_IMAGE_COUNT = 10;
    private static final int MAX_UNATTACHED_IMAGE_COUNT = 10;
    private static final int MAX_CLEANUP_ATTEMPTS = 3;

    private static final long MAX_IMAGE_SIZE =
            5L * 1024L * 1024L;

    private static final Set<String> ALLOWED_CONTENT_TYPES =
            Set.of(
                    "image/jpeg",
                    "image/png",
                    "image/webp"
            );

    private final UserRepository userRepository;
    private final ReviewImageRepository imageRepository;
    private final ImageStorage imageStorage;
    private final ImageContentValidator imageContentValidator;
    private final ImageCleanupTaskService cleanupTaskService;

    public ReviewImageService(
            UserRepository userRepository,
            ReviewImageRepository imageRepository,
            ImageStorage imageStorage,
            ImageContentValidator imageContentValidator, ImageCleanupTaskService cleanupTaskService
    ) {
        this.userRepository = userRepository;
        this.imageRepository = imageRepository;
        this.imageStorage = imageStorage;
        this.imageContentValidator = imageContentValidator;
        this.cleanupTaskService = cleanupTaskService;
    }

    @Transactional
    public List<ImageUploadResult> uploadImages(
            Long userId,
            List<MultipartFile> files
    ) {
        User user = findActiveUser(userId);

        validateFiles(files);
        validateUnattachedImageLimit(
                userId,
                files.size()
        );

        List<String> uploadedUrls = new ArrayList<>();
        List<ImageUploadResult> results = new ArrayList<>();

        AtomicBoolean cleanupStarted =
                new AtomicBoolean(false);

        try {
            for (MultipartFile file : files) {
                results.add(
                        uploadImage(
                                user,
                                file,
                                uploadedUrls
                        )
                );
            }

            imageRepository.flush();

            registerRollbackCleanup(
                    uploadedUrls,
                    cleanupStarted
            );

            return results;
        } catch (RuntimeException exception) {
            cleanupOnce(
                    uploadedUrls,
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
                                ErrorCode.UNAUTHORIZED
                        )
                );

        if (user.getDeletedAt() != null) {
            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }

        return user;
    }

    private void validateUnattachedImageLimit(
            Long userId,
            int newImageCount
    ) {
        long currentImageCount =
                imageRepository
                        .countByUserIdAndReviewIsNull(userId);

        if (currentImageCount + newImageCount
                > MAX_UNATTACHED_IMAGE_COUNT) {
            throw invalidFiles(
                    "연결되지 않은 이미지는 최대 10장까지 보관할 수 있습니다."
            );
        }
    }

    private void validateFiles(
            List<MultipartFile> files
    ) {
        if (files == null || files.isEmpty()) {
            throw invalidFiles(
                    "업로드할 이미지를 선택해 주세요."
            );
        }

        if (files.size() > MAX_IMAGE_COUNT) {
            throw invalidFiles(
                    "이미지는 최대 10장까지 업로드할 수 있습니다."
            );
        }

        for (MultipartFile file : files) {
            validateFile(file);
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw invalidFiles(
                    "빈 이미지 파일은 업로드할 수 없습니다."
            );
        }

        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw invalidFiles(
                    "이미지 한 장의 크기는 5MB 이하여야 합니다."
            );
        }

        if (!ALLOWED_CONTENT_TYPES.contains(
                file.getContentType()
        )) {
            throw invalidFiles(
                    "jpg, jpeg, png, webp 이미지만 업로드할 수 있습니다."
            );
        }

        if (!imageContentValidator.isValid(file)) {
            throw invalidFiles(
                    "손상되었거나 올바르지 않은 이미지 파일입니다."
            );
        }
    }

    private ImageUploadResult uploadImage(
            User user,
            MultipartFile file,
            List<String> uploadedUrls
    ) {
        String imageUrl = imageStorage.upload(file);
        uploadedUrls.add(imageUrl);

        ReviewImage image = imageRepository.save(
                ReviewImage.uploaded(user, imageUrl)
        );

        return new ImageUploadResult(
                image.getId(),
                image.getImageUrl()
        );
    }

    private BusinessException invalidFiles(
            String message
    ) {
        return new BusinessException(
                ErrorCode.INVALID_INPUT,
                Map.of("files", message)
        );
    }

    private void registerRollbackCleanup(
            List<String> uploadedUrls,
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
                                            uploadedUrls,
                                            cleanupStarted,
                                            null
                                    );
                                }
                            }
                        }
                );
    }

    private void cleanupOnce(
            List<String> uploadedUrls,
            AtomicBoolean cleanupStarted,
            RuntimeException originalException
    ) {
        if (!cleanupStarted.compareAndSet(
                false,
                true
        )) {
            return;
        }

        for (String imageUrl : uploadedUrls) {
            RuntimeException cleanupException =
                    deleteWithRetry(imageUrl);

            if (cleanupException == null) {
                continue;
            }

            recordFailedCleanup(
                    imageUrl,
                    cleanupException,
                    originalException
            );
        }
    }
    private void recordFailedCleanup(
            String imageUrl,
            RuntimeException cleanupException,
            RuntimeException originalException
    ) {
        try {
            cleanupTaskService.enqueue(
                    imageUrl,
                    cleanupException
            );
        } catch (RuntimeException recordException) {
            if (originalException != null) {
                originalException.addSuppressed(
                        recordException
                );
            } else {
                log.error(
                        "이미지 정리 재시도 작업 저장에 실패했습니다: {}",
                        imageUrl,
                        recordException
                );
            }
        }

        if (originalException != null) {
            originalException.addSuppressed(
                    cleanupException
            );
        } else {
            log.error(
                    "S3 이미지 삭제에 실패해 재시도 작업으로 저장했습니다: {}",
                    imageUrl,
                    cleanupException
            );
        }
    }

    private RuntimeException deleteWithRetry(
            String imageUrl
    ) {
        RuntimeException lastException = null;

        for (int attempt = 1;
             attempt <= MAX_CLEANUP_ATTEMPTS;
             attempt++) {
            try {
                imageStorage.delete(imageUrl);
                return null;
            } catch (RuntimeException exception) {
                lastException = exception;

                log.warn(
                        "S3 이미지 삭제 실패 ({}/{}): {}",
                        attempt,
                        MAX_CLEANUP_ATTEMPTS,
                        imageUrl
                );
            }
        }

        return lastException;
    }
}