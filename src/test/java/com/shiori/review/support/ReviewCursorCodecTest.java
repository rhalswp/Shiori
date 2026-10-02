package com.shiori.review.support;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.ReviewCursor;
import com.shiori.review.dto.request.ReviewExploreSort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReviewCursorCodecTest {

    private ReviewCursorCodec codec;

    @BeforeEach
    void setUp() {
        codec = new ReviewCursorCodec(JsonMapper.builder().build());
    }

    @Test
    void roundTripsLatestCursor() {
        ReviewCursor original = ReviewCursor.of(
                ReviewExploreSort.LATEST,
                "2026-10-02T10:00:00+09:00",
                501L
        );

        String encoded = codec.encode(original);

        assertThat(encoded).matches("[A-Za-z0-9_-]+");
        assertThat(codec.decode(encoded, ReviewExploreSort.LATEST))
                .isEqualTo(original);
    }

    @Test
    void roundTripsCountCursors() {
        for (ReviewExploreSort sort : new ReviewExploreSort[]{
                ReviewExploreSort.POPULAR,
                ReviewExploreSort.VIEW
        }) {
            ReviewCursor original = ReviewCursor.of(sort, "0", 501L);

            assertThat(codec.decode(codec.encode(original), sort))
                    .isEqualTo(original);
        }
    }

    @Test
    void returnsNullWhenCursorIsAbsent() {
        assertThat(codec.decode(null, ReviewExploreSort.LATEST))
                .isNull();
    }

    @Test
    void rejectsMalformedEncodedValues() {
        assertInvalid("", ReviewExploreSort.LATEST);
        assertInvalid("   ", ReviewExploreSort.LATEST);
        assertInvalid("invalid!", ReviewExploreSort.LATEST);
        assertInvalid("A", ReviewExploreSort.LATEST);
        assertInvalid("a".repeat(1025), ReviewExploreSort.LATEST);
        assertInvalid(encodeRaw("not-json"), ReviewExploreSort.LATEST);
    }

    @Test
    void rejectsUnsupportedVersion() {
        assertInvalid(
                codec.encode(new ReviewCursor(
                        2,
                        ReviewExploreSort.POPULAR,
                        "34",
                        501L
                )),
                ReviewExploreSort.POPULAR
        );
    }

    @Test
    void rejectsSortMismatch() {
        ReviewCursor cursor = ReviewCursor.of(
                ReviewExploreSort.POPULAR,
                "34",
                501L
        );

        assertInvalid(codec.encode(cursor), ReviewExploreSort.VIEW);
    }

    @Test
    void rejectsMissingFieldsAndInvalidIds() {
        assertInvalid(encodeRaw("null"), ReviewExploreSort.LATEST);
        assertInvalid(encodeRaw("{}"), ReviewExploreSort.LATEST);

        assertInvalid(
                codec.encode(ReviewCursor.of(
                        ReviewExploreSort.POPULAR,
                        "34",
                        0L
                )),
                ReviewExploreSort.POPULAR
        );

        assertInvalid(
                codec.encode(ReviewCursor.of(
                        ReviewExploreSort.POPULAR,
                        null,
                        501L
                )),
                ReviewExploreSort.POPULAR
        );
    }

    @Test
    void rejectsInvalidSortValues() {
        assertInvalid(
                codec.encode(ReviewCursor.of(
                        ReviewExploreSort.LATEST,
                        "2026-10-02",
                        501L
                )),
                ReviewExploreSort.LATEST
        );

        for (String value : new String[]{
                "-1", "1.5", "abc", "2147483648"
        }) {
            assertInvalid(
                    codec.encode(ReviewCursor.of(
                            ReviewExploreSort.POPULAR,
                            value,
                            501L
                    )),
                    ReviewExploreSort.POPULAR
            );
        }
    }

    private void assertInvalid(
            String encoded,
            ReviewExploreSort sort
    ) {
        assertThatThrownBy(() -> codec.decode(encoded, sort))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        exception -> assertThat(exception.getErrorCode())
                                .isEqualTo(ErrorCode.INVALID_INPUT)
                );
    }

    private String encodeRaw(String value) {
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}