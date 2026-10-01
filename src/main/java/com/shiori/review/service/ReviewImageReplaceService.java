package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewImage;
import com.shiori.review.repository.ReviewImageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ReviewImageReplaceService {

    private static final int MAX_IMAGE_COUNT = 10;

    private final ReviewImageRepository imageRepository;
    private final ImageCleanupTaskService cleanupTaskService;
    private final ImageDeletionRetryService retryService;

    public ReviewImageReplaceService(
            ReviewImageRepository imageRepository,
            ImageCleanupTaskService cleanupTaskService,
            ImageDeletionRetryService retryService
    ) {
        this.imageRepository = imageRepository;
        this.cleanupTaskService = cleanupTaskService;
        this.retryService = retryService;
    }

    /** 리뷰에 연결된 이미지 구성을 요청 내용으로 교체한다. */
    @Transactional
    public String replace(
            Long userId,
            Review review,
            List<Long> imageIds,
            Long thumbnailImageId
    ) {
        List<Long> requestedIds =
                imageIds == null
                        ? List.of()
                        : List.copyOf(imageIds);

        validateRequest(
                requestedIds,
                thumbnailImageId
        );

        List<ReviewImage> attachedImages =
                imageRepository.findAttachedForUpdate(
                        review.getId()
                );

        Map<Long, ReviewImage> attachedById =
                attachedImages.stream()
                        .collect(
                                Collectors.toMap(
                                        ReviewImage::getId,
                                        Function.identity()
                                )
                        );

        Set<Long> requestedIdSet =
                new HashSet<>(requestedIds);

        Set<Long> newImageIds =
                new HashSet<>(requestedIdSet);

        newImageIds.removeAll(
                attachedById.keySet()
        );

        Map<Long, ReviewImage> newImages =
                loadNewImages(
                        userId,
                        newImageIds
                );

        Long selectedThumbnailId =
                selectThumbnail(
                        requestedIds,
                        thumbnailImageId
                );

        for (int index = 0;
             index < requestedIds.size();
             index++) {
            Long imageId = requestedIds.get(index);

            ReviewImage attached =
                    attachedById.get(imageId);

            boolean thumbnail =
                    imageId.equals(
                            selectedThumbnailId
                    );

            if (attached != null) {
                attached.updateAttachment(
                        review,
                        index,
                        thumbnail
                );
                continue;
            }

            newImages.get(imageId).attachTo(
                    review,
                    index,
                    thumbnail
            );
        }

        List<ReviewImage> removedImages =
                attachedImages.stream()
                        .filter(image ->
                                !requestedIdSet.contains(
                                        image.getId()
                                )
                        )
                        .toList();

        deleteRemovedImages(removedImages);

        if (selectedThumbnailId == null) {
            return null;
        }

        ReviewImage thumbnail =
                attachedById.get(
                        selectedThumbnailId
                );

        if (thumbnail == null) {
            thumbnail =
                    newImages.get(
                            selectedThumbnailId
                    );
        }

        return thumbnail.getImageUrl();
    }

    private Map<Long, ReviewImage> loadNewImages(
            Long userId,
            Set<Long> imageIds
    ) {
        if (imageIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, ReviewImage> images =
                imageRepository
                        .findAvailableForUpdate(
                                imageIds,
                                userId
                        )
                        .stream()
                        .collect(
                                Collectors.toMap(
                                        ReviewImage::getId,
                                        Function.identity()
                                )
                        );

        if (images.size() != imageIds.size()) {
            throw invalidImages(
                    "사용할 수 없는 이미지가 포함되어 있습니다."
            );
        }

        return images;
    }

    private void deleteRemovedImages(
            List<ReviewImage> images
    ) {
        if (images.isEmpty()) {
            return;
        }

        List<String> imageUrls =
                new ArrayList<>();

        for (ReviewImage image : images) {
            imageUrls.add(image.getImageUrl());
            cleanupTaskService.enqueuePending(
                    image.getImageUrl()
            );
        }

        imageRepository.deleteAll(images);

        TransactionSynchronizationManager
                .registerSynchronization(
                        new TransactionSynchronization() {
                            @Override
                            public void afterCommit() {
                                imageUrls.forEach(
                                        retryService::retryNow
                                );
                            }
                        }
                );
    }

    private void validateRequest(
            List<Long> imageIds,
            Long thumbnailImageId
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

        if (thumbnailImageId != null
                && !imageIds.contains(
                thumbnailImageId
        )) {
            throw invalidImages(
                    "대표 이미지는 등록할 이미지 중에서 선택해 주세요."
            );
        }

        if (imageIds.isEmpty()
                && thumbnailImageId != null) {
            throw invalidImages(
                    "등록된 이미지가 없어 대표 이미지를 선택할 수 없습니다."
            );
        }

        if (imageIds.size() > 1
                && thumbnailImageId == null) {
            throw invalidImages(
                    "이미지가 여러 장이면 대표 이미지를 선택해 주세요."
            );
        }
    }

    private Long selectThumbnail(
            List<Long> imageIds,
            Long thumbnailImageId
    ) {
        if (imageIds.isEmpty()) {
            return null;
        }

        if (imageIds.size() == 1) {
            return imageIds.getFirst();
        }

        return thumbnailImageId;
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