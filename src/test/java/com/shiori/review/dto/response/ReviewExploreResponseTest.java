package com.shiori.review.dto.response;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReviewExploreResponseTest {

    @Test
    void createsEmptyLastPage() {
        ReviewExploreResponse response = new ReviewExploreResponse(
                List.of(),
                null,
                false
        );

        assertThat(response.content()).isEmpty();
        assertThat(response.nextCursor()).isNull();
        assertThat(response.hasNext()).isFalse();
    }

    @Test
    void preservesPaginationInformation() {
        ReviewExploreResponse response = new ReviewExploreResponse(
                List.of(),
                "opaque-cursor",
                true
        );

        assertThat(response.nextCursor()).isEqualTo("opaque-cursor");
        assertThat(response.hasNext()).isTrue();
    }

    @Test
    void copiesOriginalList() {
        List<UserReviewSummaryResponse> original = new ArrayList<>();

        ReviewExploreResponse response = new ReviewExploreResponse(
                original,
                null,
                false
        );

        original.add(null);

        assertThat(original).hasSize(1);
        assertThat(response.content()).isEmpty();
    }

    @Test
    void preventsResponseListModification() {
        ReviewExploreResponse response = new ReviewExploreResponse(
                List.of(),
                null,
                false
        );

        assertThatThrownBy(() -> response.content().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }
}