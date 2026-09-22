package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.storage.ImageStorage;
import com.shiori.review.entity.ReviewImage;
import com.shiori.review.repository.ReviewImageRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import com.shiori.global.storage.ImageContentValidator;
import com.shiori.review.entity.Review;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.ArrayList;
import java.util.HashSet;



@Service
public class ReviewImageService {
    private final ImageContentValidator imageContentValidator;
    private static final int MAX_IMAGE_COUNT = 10;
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

    public ReviewImageService(
            UserRepository userRepository,
            ReviewImageRepository imageRepository,
            ImageStorage imageStorage,
            ImageContentValidator imageContentValidator
    ) {
        this.userRepository = userRepository;
        this.imageRepository = imageRepository;
        this.imageStorage = imageStorage;
        this.imageContentValidator = imageContentValidator;
    }

    @Transactional
    public List<ImageUploadResult> uploadImages(
            Long userId,
            List<MultipartFile> files
    ) {
        User user = findActiveUser(userId);
        validateFiles(files);

        List<String> uploadedUrls = new ArrayList<>();
        List<ImageUploadResult> results = new ArrayList<>();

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

            /*
             * DB 오류를 트랜잭션 종료 시점까지 미루지 않고
             * 보상 삭제가 가능한 try 블록 안에서 확인한다.
             */
            imageRepository.flush();

            return List.copyOf(results);
        } catch (RuntimeException exception) {
            deleteUploadedImages(
                    uploadedUrls,
                    exception
            );
            throw exception;
        }
    }

    private User findActiveUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.UNAUTHORIZED)
                );

        if (user.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        return user;
    }

    private void validateFiles(List<MultipartFile> files) {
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

    private BusinessException invalidFiles(String message) {
        return new BusinessException(
                ErrorCode.INVALID_INPUT,
                Map.of("files", message)
        );
    }

    private BusinessException invalidImages(String message) {
        return new BusinessException(
                ErrorCode.INVALID_INPUT,
                Map.of("imageIds", message)
        );
    }
    private void deleteUploadedImages(
            List<String> uploadedUrls,
            RuntimeException originalException
    ) {
        for (String imageUrl : uploadedUrls) {
            try {
                imageStorage.delete(imageUrl);
            } catch (RuntimeException cleanupException) {
                /*
                 * 삭제 실패가 원래 업로드·DB 오류를 가리지 않도록
                 * 보조 예외로 기록한다.
                 */
                originalException.addSuppressed(
                        cleanupException
                );
            }
        }
    }
    @Transactional
    public void attachImages(
            Long userId,
            Review review,
            List<Long> imageIds,
            Long thumbnailImageId
    ) {
        if (imageIds == null || imageIds.isEmpty()) {
            if (thumbnailImageId != null) {
                throw invalidImages(
                        "등록된 이미지가 없어 대표 이미지를 선택할 수 없습니다."
                );
            }
            return;
        }

        if (imageIds.size() > MAX_IMAGE_COUNT) {
            throw invalidImages(
                    "이미지는 최대 10장까지 등록할 수 있습니다."
            );
        }

        if (new HashSet<>(imageIds).size() != imageIds.size()) {
            throw invalidImages(
                    "중복된 이미지가 포함되어 있습니다."
            );
        }

        if (thumbnailImageId != null
                && !imageIds.contains(thumbnailImageId)) {
            throw invalidImages(
                    "대표 이미지는 등록할 이미지 중에서 선택해 주세요."
            );
        }

        if (imageIds.size() > 1 && thumbnailImageId == null) {
            throw invalidImages(
                    "이미지가 여러 장이면 대표 이미지를 선택해 주세요."
            );
        }

        Long selectedThumbnailId =
                imageIds.size() == 1
                        ? imageIds.getFirst()
                        : thumbnailImageId;

        for (int index = 0; index < imageIds.size(); index++) {
            Long imageId = imageIds.get(index);

            ReviewImage image = imageRepository
                    .findByIdAndUserIdAndReviewIsNull(
                            imageId,
                            userId
                    )
                    .orElseThrow(() -> invalidImages(
                            "사용할 수 없는 이미지가 포함되어 있습니다."
                    ));

            image.attachTo(
                    review,
                    index,
                    imageId.equals(selectedThumbnailId)
            );
        }
    }

}