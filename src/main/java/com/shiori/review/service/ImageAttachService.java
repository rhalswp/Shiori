package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewImage;
import com.shiori.review.repository.ReviewImageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ImageAttachService {

    private static final int MAX_IMAGE_COUNT = 10;

    private final ReviewImageRepository imageRepository;

    public ImageAttachService(
            ReviewImageRepository imageRepository
    ) {
        this.imageRepository = imageRepository;
    }

    /** 이미지를 연결하고 선택된 대표 이미지 주소를 반환한다. */
    @Transactional
    public String attach(
            Long userId,
            Review review,
            List<Long> imageIds,
            Long thumbnailImageId
    ) {
        if (imageIds == null || imageIds.isEmpty()) {
            validateEmptyImages(thumbnailImageId);
            return null;
        }

        validateImageIds(imageIds);
        validateThumbnail(
                imageIds,
                thumbnailImageId
        );

        Long selectedThumbnailId =
                imageIds.size() == 1
                        ? imageIds.getFirst()
                        : thumbnailImageId;

        Set<Long> requestedIds =
                new HashSet<>(imageIds);

        Map<Long, ReviewImage> availableImages =
                imageRepository
                        .findAvailableForUpdate(
                                requestedIds,
                                userId
                        )
                        .stream()
                        .collect(
                                Collectors.toMap(
                                        ReviewImage::getId,
                                        Function.identity()
                                )
                        );

        if (availableImages.size()
                != imageIds.size()) {
            throw invalidImages(
                    "사용할 수 없는 이미지가 포함되어 있습니다."
            );
        }

        for (int index = 0;
             index < imageIds.size();
             index++) {
            Long imageId = imageIds.get(index);

            ReviewImage image =
                    availableImages.get(imageId);

            image.attachTo(
                    review,
                    index,
                    imageId.equals(
                            selectedThumbnailId
                    )
            );
        }

        return availableImages
                .get(selectedThumbnailId)
                .getImageUrl();
    }

    private void validateEmptyImages(
            Long thumbnailImageId
    ) {
        if (thumbnailImageId != null) {
            throw invalidImages(
                    "등록된 이미지가 없어 대표 이미지를 선택할 수 없습니다."
            );
        }
    }

    private void validateImageIds(
            List<Long> imageIds
    ) {
        if (imageIds.size() > MAX_IMAGE_COUNT) {
            throw invalidImages(
                    "이미지는 최대 10장까지 등록할 수 있습니다."
            );
        }

        if (imageIds.stream().anyMatch(
                id -> id == null || id <= 0
        )) {
            throw invalidImages(
                    "올바른 이미지 ID를 입력해 주세요."
            );
        }

        if (new HashSet<>(imageIds).size()
                != imageIds.size()) {
            throw invalidImages(
                    "중복된 이미지가 포함되어 있습니다."
            );
        }
    }

    private void validateThumbnail(
            List<Long> imageIds,
            Long thumbnailImageId
    ) {
        if (thumbnailImageId != null
                && !imageIds.contains(
                thumbnailImageId
        )) {
            throw invalidImages(
                    "대표 이미지는 등록할 이미지 중에서 선택해 주세요."
            );
        }

        if (imageIds.size() > 1
                && thumbnailImageId == null) {
            throw invalidImages(
                    "이미지가 여러 장이면 대표 이미지를 선택해 주세요."
            );
        }
    }

    private BusinessException invalidImages(
            String message
    ) {
        return new BusinessException(
                ErrorCode.INVALID_INPUT,
                Map.of(
                        "imageIds",
                        message
                )
        );
    }
}