package com.shiori.global.storage.s3;

import com.shiori.global.storage.ImageStorage;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.UUID;

@Component
public class S3ImageStorage implements ImageStorage {

    private static final String DIRECTORY = "reviews";

    private final S3Client s3Client;
    private final S3Properties properties;

    public S3ImageStorage(
            S3Client s3Client,
            S3Properties properties
    ) {
        this.s3Client = s3Client;
        this.properties = properties;
    }

    @Override
    public String upload(MultipartFile file) {
        if (properties.bucket() == null
                || properties.bucket().isBlank()) {
            throw new IllegalStateException(
                    "AWS S3 bucket is not configured."
            );
        }

        String extension = findExtension(file.getContentType());
        String key = DIRECTORY
                + "/"
                + UUID.randomUUID()
                + "."
                + extension;

        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(properties.bucket())
                    .key(key)
                    .contentType(file.getContentType())
                    .contentLength(file.getSize())
                    .build();

            s3Client.putObject(
                    request,
                    RequestBody.fromBytes(file.getBytes())
            );
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "이미지 파일을 읽을 수 없습니다.",
                    exception
            );
        }

        return "https://"
                + properties.bucket()
                + ".s3."
                + properties.region()
                + ".amazonaws.com/"
                + key;
    }

    private String findExtension(String contentType) {
        if ("image/jpeg".equals(contentType)) {
            return "jpg";
        }
        if ("image/png".equals(contentType)) {
            return "png";
        }
        if ("image/webp".equals(contentType)) {
            return "webp";
        }

        throw new IllegalArgumentException(
                "지원하지 않는 이미지 형식입니다."
        );
    }
}