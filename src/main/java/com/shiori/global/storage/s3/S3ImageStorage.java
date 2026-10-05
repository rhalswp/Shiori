package com.shiori.global.storage.s3;

import com.shiori.global.storage.ImageStorage;
import com.shiori.global.storage.ImageDirectory;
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
    public String upload(
            MultipartFile file,
            ImageDirectory directory
    ) {
        if (properties.bucket() == null
                || properties.bucket().isBlank()) {
            throw new IllegalStateException(
                    "AWS S3 bucket is not configured."
            );
        }

        String extension =
                findExtension(file.getContentType());

        String key = directory.getPath()
                + "/"
                + UUID.randomUUID()
                + "."
                + extension;

        try {
            PutObjectRequest request =
                    PutObjectRequest.builder()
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
        if (!isManaged(imageUrl)) {
            throw new IllegalArgumentException(
                    "S3 이미지 주소가 올바르지 않습니다."
            );
        }

        URI uri = URI.create(imageUrl);
        String key = uri.getPath().substring(1);

        DeleteObjectRequest request =
                DeleteObjectRequest.builder()
                        .bucket(properties.bucket())
                        .key(key)
                        .build();

        s3Client.deleteObject(request);
    }

    @Override
    public boolean isManaged(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return false;
        }

        URI uri;

        try {
            uri = URI.create(imageUrl);
        } catch (IllegalArgumentException exception) {
            return false;
        }

        String expectedHost = properties.bucket()
                + ".s3."
                + properties.region()
                + ".amazonaws.com";

        if (!expectedHost.equalsIgnoreCase(uri.getHost())) {
            return false;
        }

        String path = uri.getPath();

        if (path == null || path.length() <= 1) {
            return false;
        }

        String key = path.substring(1);

        for (ImageDirectory directory
                : ImageDirectory.values()) {
            if (key.startsWith(
                    directory.getPath() + "/"
            )) {
                return true;
            }
        }

        return false;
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