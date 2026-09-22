package com.shiori.global.storage;

import org.springframework.web.multipart.MultipartFile;

public interface ImageStorage {

    String upload(MultipartFile file);

    void delete(String imageUrl);
}