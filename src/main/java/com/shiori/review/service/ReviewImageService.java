package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.storage.ImageStorage;
import com.shiori.review.entity.ReviewImage;
import com.shiori.review.repository.ReviewImageRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ReviewImageService {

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
            ImageStorage imageStorage
    ) {
        this.userRepository = userRepository;
        this.imageRepository = imageRepository;
        this.imageStorage = imageStorage;
    }

    /**
     * 모든 파일을 먼저 검증한 뒤 S3 업로드와 DB 저장을 수행한다.
     */
    @Transactional
    public List<ImageUploadResult> uploadImages(
            Long userId,
            List<MultipartFile> files
    ) {
        User user = findActiveUser(userId);
        validateFiles(files);

        return files.stream()
                .map(file -> uploadImage(user, file))
                .toList();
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
    }

    private ImageUploadResult uploadImage(
            User user,
            MultipartFile file
    ) {
        String imageUrl = imageStorage.upload(file);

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
}