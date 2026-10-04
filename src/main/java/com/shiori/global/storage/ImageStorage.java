package com.shiori.global.storage;

import org.springframework.web.multipart.MultipartFile;

public interface ImageStorage {

    default String upload(MultipartFile file) {
        return upload(
                file,
                ImageDirectory.REVIEW
        );
    }

    String upload(
            MultipartFile file,
            ImageDirectory directory
    );

    void delete(String imageUrl);

    boolean isManaged(String imageUrl);
}