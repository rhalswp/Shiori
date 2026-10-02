package com.shiori.review.dto.request;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReviewExploreRequestTest {

    private static ValidatorFactory validatorFactory;

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void appliesDefaultsWhenParametersAreAbsent() {
        ReviewExploreRequest request = new ReviewExploreRequest(
                null, null, null, null, null, null, null
        );

        assertThat(request.resolvedSize()).isEqualTo(20);
        assertThat(request.resolvedSort()).isEqualTo(ReviewExploreSort.LATEST);
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void resolvesProvidedSizeAndSort() {
        ReviewExploreRequest request = new ReviewExploreRequest(
                1L,
                List.of(2L),
                List.of(3L),
                "인생책",
                null,
                10,
                "popular"
        );

        assertThat(request.resolvedSize()).isEqualTo(10);
        assertThat(request.resolvedSort()).isEqualTo(ReviewExploreSort.POPULAR);
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void fallsBackToLatestForInvalidSort() {
        ReviewExploreRequest request = new ReviewExploreRequest(
                null, null, null, null, null, null, "UNKNOWN"
        );

        assertThat(request.resolvedSort()).isEqualTo(ReviewExploreSort.LATEST);
    }

    @Test
    void rejectsNonPositiveIdsAndSize() {
        ReviewExploreRequest request = new ReviewExploreRequest(
                0L,
                List.of(-1L),
                List.of(0L),
                null,
                null,
                0,
                null
        );

        assertThat(validator.validate(request)).hasSize(4);
    }
}