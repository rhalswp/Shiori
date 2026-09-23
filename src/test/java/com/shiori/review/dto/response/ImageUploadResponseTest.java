package com.shiori.review.dto.response;

import com.shiori.review.service.ImageUploadResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ImageUploadResponseTest {

    @Test
    void convertsUploadResultsToImageItems() {
        List<ImageUploadResult> results = List.of(
                new ImageUploadResult(
                        11L,
                        "https://s3.example/reviews/first.jpg"
                ),
                new ImageUploadResult(
                        12L,
                        "https://s3.example/reviews/second.webp"
                )
        );

        ImageUploadResponse response =
                ImageUploadResponse.from(results);

        assertEquals(2, response.images().size());

        ImageUploadResponse.ImageItem first =
                response.images().getFirst();

        assertAll(
                () -> assertEquals(11L, first.id()),
                () -> assertEquals(
                        "https://s3.example/reviews/first.jpg",
                        first.imageUrl()
                )
        );
    }
}