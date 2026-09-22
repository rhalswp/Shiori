package com.shiori.global.storage.s3;

import com.shiori.global.storage.ImageStorage;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;

import java.io.IOException;
import java.util.UUID;
import java.net.URI;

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

    @Override
    public void delete(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            throw new IllegalArgumentException(
                    "S3 이미지 주소가 필요합니다."
            );
        }

        String expectedHost = properties.bucket()
                + ".s3."
                + properties.region()
                + ".amazonaws.com";

        URI uri;

        try {
            uri = URI.create(imageUrl);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "S3 이미지 주소가 올바르지 않습니다.",
                    exception
            );
        }

        if (!expectedHost.equalsIgnoreCase(uri.getHost())) {
            throw new IllegalArgumentException(
                    "S3 이미지 주소가 올바르지 않습니다."
            );
        }

        String path = uri.getPath();

        if (path == null
                || path.length() <= 1
                || !path.substring(1).startsWith(
                DIRECTORY + "/"
        )) {
            throw new IllegalArgumentException(
                    "S3 이미지 주소가 올바르지 않습니다."
            );
        }

        String key = path.substring(1);

        DeleteObjectRequest request =
                DeleteObjectRequest.builder()
                        .bucket(properties.bucket())
                        .key(key)
                        .build();

        s3Client.deleteObject(request);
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