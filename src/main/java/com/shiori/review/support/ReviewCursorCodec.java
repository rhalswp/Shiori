package com.shiori.review.support;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.ReviewCursor;
import com.shiori.review.dto.request.ReviewExploreSort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Base64;

@Component
@RequiredArgsConstructor
public class ReviewCursorCodec {

    private static final int MAX_CURSOR_LENGTH = 1024;

    private final ObjectMapper objectMapper;

    public String encode(ReviewCursor cursor) {
        try {
            byte[] json = objectMapper.writeValueAsBytes(cursor);

            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(json);
        } catch (JacksonException exception) {
            throw new IllegalStateException(
                    "리뷰 커서 생성에 실패했습니다.",
                    exception
            );
        }
    }

    public ReviewCursor decode(
            String encoded,
            ReviewExploreSort expectedSort
    ) {
        if (encoded == null) {
            return null;
        }

        if (encoded.isBlank()
                || encoded.length() > MAX_CURSOR_LENGTH
                || !encoded.matches("[A-Za-z0-9_-]+")) {
            throw invalidCursor();
        }

        ReviewCursor cursor;

        try {
            byte[] json = Base64.getUrlDecoder().decode(encoded);
            cursor = objectMapper.readValue(json, ReviewCursor.class);
        } catch (IllegalArgumentException | JacksonException exception) {
            throw invalidCursor();
        }

        validate(cursor, expectedSort);

        return cursor;
    }

    private void validate(
            ReviewCursor cursor,
            ReviewExploreSort expectedSort
    ) {
        if (cursor == null
                || cursor.version() != ReviewCursor.CURRENT_VERSION
                || cursor.sort() == null
                || cursor.sort() != expectedSort
                || cursor.reviewId() == null
                || cursor.reviewId() <= 0
                || cursor.value() == null
                || cursor.value().isBlank()) {
            throw invalidCursor();
        }

        switch (cursor.sort()) {
            case LATEST -> validatePublishedAt(cursor.value());
            case POPULAR, VIEW -> validateCount(cursor.value());
        }
    }

    private void validatePublishedAt(String value) {
        try {
            OffsetDateTime.parse(value);
        } catch (DateTimeParseException exception) {
            throw invalidCursor();
        }
    }

    private void validateCount(String value) {
        if (!value.matches("[0-9]+")) {
            throw invalidCursor();
        }

        try {
            if (Integer.parseInt(value) < 0) {
                throw invalidCursor();
            }
        } catch (NumberFormatException exception) {
            throw invalidCursor();
        }
    }

    private BusinessException invalidCursor() {
        return new BusinessException(ErrorCode.INVALID_INPUT);
    }
}