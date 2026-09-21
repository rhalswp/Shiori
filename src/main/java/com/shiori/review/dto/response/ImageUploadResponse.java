package com.shiori.review.dto.response;

import com.shiori.review.service.ImageUploadResult;

import java.util.List;

public record ImageUploadResponse(
        List<ImageItem> images
) {

    public static ImageUploadResponse from(
            List<ImageUploadResult> results
    ) {
        List<ImageItem> images = results.stream()
                .map(result -> new ImageItem(
                        result.id(),
                        result.imageUrl()
                ))
                .toList();

        return new ImageUploadResponse(images);
    }

    public record ImageItem(
            Long id,
            String imageUrl
    ) {
    }
}