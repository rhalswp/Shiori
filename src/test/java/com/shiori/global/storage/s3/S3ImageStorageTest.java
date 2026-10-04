package com.shiori.global.storage.s3;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectResponse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shiori.global.storage.ImageDirectory;

@ExtendWith(MockitoExtension.class)
class S3ImageStorageTest {

    @Mock
    private S3Client s3Client;

    private S3ImageStorage imageStorage;

    @BeforeEach
    void setUp() {
        imageStorage = new S3ImageStorage(
                s3Client,
                new S3Properties(
                        "ap-northeast-2",
                        "shiori-test"
                )
        );
    }

    @Test
    void uploadsImageToReviewDirectory() {
        MockMultipartFile file = new MockMultipartFile(
                "files",
                "review.png",
                "image/png",
                "image-content".getBytes()
        );

        when(s3Client.putObject(
                any(PutObjectRequest.class),
                any(RequestBody.class)
        )).thenReturn(PutObjectResponse.builder().build());

        String imageUrl = imageStorage.upload(file);

        ArgumentCaptor<PutObjectRequest> requestCaptor =
                ArgumentCaptor.forClass(PutObjectRequest.class);

        verify(s3Client).putObject(
                requestCaptor.capture(),
                any(RequestBody.class)
        );

        PutObjectRequest request = requestCaptor.getValue();

        assertEquals("shiori-test", request.bucket());
        assertEquals("image/png", request.contentType());
        assertEquals(file.getSize(), request.contentLength());
        assertTrue(request.key().matches(
                "reviews/[0-9a-f-]+\\.png"
        ));
        assertEquals(
                "https://shiori-test.s3.ap-northeast-2.amazonaws.com/"
                        + request.key(),
                imageUrl
        );
    }

    @Test
    void uploadsImageToProfileDirectory() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "profile.webp",
                "image/webp",
                "image-content".getBytes()
        );

        when(s3Client.putObject(
                any(PutObjectRequest.class),
                any(RequestBody.class)
        )).thenReturn(
                PutObjectResponse.builder().build()
        );

        String imageUrl = imageStorage.upload(
                file,
                ImageDirectory.PROFILE
        );

        ArgumentCaptor<PutObjectRequest> requestCaptor =
                ArgumentCaptor.forClass(
                        PutObjectRequest.class
                );

        verify(s3Client).putObject(
                requestCaptor.capture(),
                any(RequestBody.class)
        );

        PutObjectRequest request =
                requestCaptor.getValue();

        assertEquals("shiori-test", request.bucket());
        assertEquals("image/webp", request.contentType());
        assertEquals(file.getSize(), request.contentLength());
        assertTrue(
                request.key().matches(
                        "profiles/[0-9a-f-]+\\.webp"
                )
        );
        assertEquals(
                "https://shiori-test"
                        + ".s3.ap-northeast-2.amazonaws.com/"
                        + request.key(),
                imageUrl
        );
    }
    @Test
    void rejectsUnsupportedContentType() {
        MockMultipartFile file = new MockMultipartFile(
                "files",
                "review.gif",
                "image/gif",
                "image-content".getBytes()
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> imageStorage.upload(file)
        );

        assertEquals(
                "지원하지 않는 이미지 형식입니다.",
                exception.getMessage()
        );
    }

    @Test
    void rejectsMissingBucketConfiguration() {
        S3ImageStorage storage = new S3ImageStorage(
                s3Client,
                new S3Properties("ap-northeast-2", "")
        );

        MockMultipartFile file = new MockMultipartFile(
                "files",
                "review.jpg",
                "image/jpeg",
                "image-content".getBytes()
        );

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> storage.upload(file)
        );

        assertEquals(
                "AWS S3 bucket is not configured.",
                exception.getMessage()
        );
    }

    @Test
    void deletesUploadedReviewImage() {
        String imageUrl =
                "https://shiori-test.s3.ap-northeast-2.amazonaws.com/"
                        + "reviews/image-id.jpg";

        when(s3Client.deleteObject(
                any(DeleteObjectRequest.class)
        )).thenReturn(
                DeleteObjectResponse.builder().build()
        );

        imageStorage.delete(imageUrl);

        ArgumentCaptor<DeleteObjectRequest> requestCaptor =
                ArgumentCaptor.forClass(
                        DeleteObjectRequest.class
                );

        verify(s3Client).deleteObject(
                requestCaptor.capture()
        );

        DeleteObjectRequest request =
                requestCaptor.getValue();

        assertEquals("shiori-test", request.bucket());
        assertEquals(
                "reviews/image-id.jpg",
                request.key()
        );
    }

    @Test
    void deletesUploadedProfileImage() {
        String imageUrl =
                "https://shiori-test"
                        + ".s3.ap-northeast-2.amazonaws.com/"
                        + "profiles/profile-id.jpg";

        when(s3Client.deleteObject(
                any(DeleteObjectRequest.class)
        )).thenReturn(
                DeleteObjectResponse.builder().build()
        );

        imageStorage.delete(imageUrl);

        ArgumentCaptor<DeleteObjectRequest> requestCaptor =
                ArgumentCaptor.forClass(
                        DeleteObjectRequest.class
                );

        verify(s3Client).deleteObject(
                requestCaptor.capture()
        );

        DeleteObjectRequest request =
                requestCaptor.getValue();

        assertEquals("shiori-test", request.bucket());
        assertEquals(
                "profiles/profile-id.jpg",
                request.key()
        );
    }

    @Test
    void identifiesManagedProfileImage() {
        String managedImage =
                "https://shiori-test"
                        + ".s3.ap-northeast-2.amazonaws.com/"
                        + "profiles/profile-id.png";

        String externalImage =
                "https://example.com/profile.png";

        assertTrue(imageStorage.isManaged(managedImage));
        assertFalse(imageStorage.isManaged(externalImage));
    }

    @Test
    void rejectsImageUrlFromDifferentBucket() {
        String imageUrl =
                "https://other-bucket.s3.ap-northeast-2.amazonaws.com/"
                        + "reviews/image-id.jpg";

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> imageStorage.delete(imageUrl)
        );

        assertEquals(
                "S3 이미지 주소가 올바르지 않습니다.",
                exception.getMessage()
        );
    }
}