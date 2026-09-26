package com.shiori.review.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.review.dto.response.ImageUploadResponse;
import com.shiori.review.service.ImageUploadResult;
import com.shiori.review.service.ReviewImageDeleteService;
import com.shiori.review.service.ReviewImageService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reviews/images")
public class ReviewImageController {

    private final ReviewImageService imageService;
    private final ReviewImageDeleteService deleteService;

    public ReviewImageController(
            ReviewImageService imageService,
            ReviewImageDeleteService deleteService
    ) {
        this.imageService = imageService;
        this.deleteService = deleteService;
    }

    @PostMapping(
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ApiResponse<ImageUploadResponse>>
    uploadImages(
            @AuthenticationPrincipal Jwt jwt,
            @RequestPart("files") List<MultipartFile> files
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        List<ImageUploadResult> results =
                imageService.uploadImages(userId, files);

        return ResponseEntity.ok(
                ApiResponse.success(
                        ImageUploadResponse.from(results)
                )
        );
    }

    @DeleteMapping("/{imageId}")
    public ResponseEntity<ApiResponse<Void>> deleteImage(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long imageId
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        deleteService.delete(userId, imageId);

        return ResponseEntity.ok(
                ApiResponse.success(null)
        );
    }
}