package com.shiori.review.dto.request;

import com.shiori.review.entity.ReviewStatus;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReviewWriteRequestTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsDraftWithoutPublishFields() {
        ReviewWriteRequest request = new ReviewWriteRequest(null, null, null, null,
                null, null, null, null, null, ReviewStatus.DRAFT);

        // 임시저장은 발행 필수 항목을 아직 입력하지 않아도 접수할 수 있다.
        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsOutOfRangeRatingAndTooManyHashtags() {
        ReviewWriteRequest request = new ReviewWriteRequest(null, null, null, null,
                (short) 11, null, Collections.nCopies(11, "독서"),
                List.of(), null, ReviewStatus.DRAFT);

        var violations = validator.validate(request);
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("rating")));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("hashtags")));
    }
}
