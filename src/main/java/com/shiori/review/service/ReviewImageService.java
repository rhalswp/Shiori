package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.ReviewImage;
import com.shiori.review.repository.ReviewImageRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class ReviewImageService {

    private final UserRepository userRepository;
    private final ReviewImageRepository imageRepository;

    public ReviewImageService(
            UserRepository userRepository,
            ReviewImageRepository imageRepository
    ) {
        this.userRepository = userRepository;
        this.imageRepository = imageRepository;
    }

    /**
     * 외부 저장소에 업로드된 이미지 주소와 소유자를 기록한다.
     * 이 단계에서는 아직 특정 리뷰에 이미지를 연결하지 않는다.
     */
    @Transactional
    public Long registerUploadedImage(Long userId, String imageUrl) {
        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.UNAUTHORIZED)
                );

        if (user.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        if (imageUrl == null || imageUrl.isBlank()) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT,
                    Map.of("imageUrl", "이미지 주소가 필요합니다.")
            );
        }

        ReviewImage image = ReviewImage.uploaded(
                user,
                imageUrl.trim()
        );

        return imageRepository.save(image).getId();
    }
}