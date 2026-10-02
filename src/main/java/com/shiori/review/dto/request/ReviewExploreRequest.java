package com.shiori.review.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record ReviewExploreRequest(
        @Positive
        Long bookId,

        List<@Positive Long> genreIds,

        List<@Positive Long> emotionIds,

        String hashtag,

        String cursor,

        @Min(1)
        Integer size,

        String sort
) {

    public int resolvedSize() {
        return size == null ? 20 : size;
    }

    public ReviewExploreSort resolvedSort() {
        return ReviewExploreSort.from(sort);
    }
}