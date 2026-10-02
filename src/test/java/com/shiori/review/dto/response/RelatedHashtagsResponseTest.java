package com.shiori.review.dto.response;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RelatedHashtagsResponseTest {

    @Test
    void separatesMainTagFromRelatedTags() {
        HashtagResponse mainTag =
                new HashtagResponse(1L, "인생책");

        List<HashtagResponse> relatedTags = List.of(
                new HashtagResponse(2L, "성장"),
                new HashtagResponse(3L, "위로")
        );

        RelatedHashtagsResponse response =
                new RelatedHashtagsResponse(mainTag, relatedTags);

        assertThat(response.mainTag()).isEqualTo(mainTag);
        assertThat(response.relatedTags())
                .containsExactlyElementsOf(relatedTags);
    }

    @Test
    void allowsEmptyRelatedTags() {
        RelatedHashtagsResponse response =
                new RelatedHashtagsResponse(
                        new HashtagResponse(1L, "인생책"),
                        List.of()
                );

        assertThat(response.mainTag().name()).isEqualTo("인생책");
        assertThat(response.relatedTags()).isEmpty();
    }

    @Test
    void copiesOriginalRelatedTags() {
        List<HashtagResponse> original = new ArrayList<>();
        original.add(new HashtagResponse(2L, "성장"));

        RelatedHashtagsResponse response =
                new RelatedHashtagsResponse(
                        new HashtagResponse(1L, "인생책"),
                        original
                );

        original.clear();

        assertThat(response.relatedTags())
                .containsExactly(new HashtagResponse(2L, "성장"));
    }

    @Test
    void preventsRelatedTagsModification() {
        RelatedHashtagsResponse response =
                new RelatedHashtagsResponse(
                        new HashtagResponse(1L, "인생책"),
                        List.of()
                );

        assertThatThrownBy(() ->
                response.relatedTags().add(
                        new HashtagResponse(2L, "성장")
                )
        ).isInstanceOf(UnsupportedOperationException.class);
    }
}