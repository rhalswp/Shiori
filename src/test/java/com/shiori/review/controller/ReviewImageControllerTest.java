package com.shiori.review.controller;

import com.shiori.review.service.ImageUploadResult;
import com.shiori.review.service.ReviewImageDeleteService;
import com.shiori.review.service.ReviewImageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReviewImageController.class)
class ReviewImageControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReviewImageService imageService;

    @MockitoBean
    private ReviewImageDeleteService deleteService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void uploadsReviewImages() throws Exception {
        MockMultipartFile first = new MockMultipartFile(
                "files",
                "first.jpg",
                MediaType.IMAGE_JPEG_VALUE,
                "first-image".getBytes()
        );

        MockMultipartFile second = new MockMultipartFile(
                "files",
                "second.png",
                MediaType.IMAGE_PNG_VALUE,
                "second-image".getBytes()
        );

        when(imageService.uploadImages(eq(42L), anyList()))
                .thenReturn(List.of(
                        new ImageUploadResult(
                                11L,
                                "https://s3.example/reviews/first.jpg"
                        ),
                        new ImageUploadResult(
                                12L,
                                "https://s3.example/reviews/second.png"
                        )
                ));

        mockMvc.perform(
                        multipart("/api/v1/reviews/images")
                                .file(first)
                                .file(second)
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                ))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.images.length()")
                        .value(2))
                .andExpect(jsonPath("$.data.images[0].id")
                        .value(11))
                .andExpect(jsonPath(
                        "$.data.images[0].imageUrl"
                ).value(
                        "https://s3.example/reviews/first.jpg"
                ))
                .andExpect(jsonPath("$.error").doesNotExist());

        verify(imageService).uploadImages(
                eq(42L),
                anyList()
        );
    }

    @Test
    void deletesReviewImage() throws Exception {
        mockMvc.perform(
                        delete("/api/v1/reviews/images/{imageId}", 11L)
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                ))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.error").doesNotExist());

        verify(deleteService).delete(42L, 11L);
    }

    @Test
    void rejectsUnauthenticatedUpload() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "files",
                "review.jpg",
                MediaType.IMAGE_JPEG_VALUE,
                "image".getBytes()
        );

        mockMvc.perform(
                        multipart("/api/v1/reviews/images")
                                .file(file)
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsUnauthenticatedDelete() throws Exception {
        mockMvc.perform(
                        delete("/api/v1/reviews/images/{imageId}", 11L)
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());
    }
}