package com.shiori.review.dto.request;

import java.util.Locale;

public enum ReviewExploreSort {

    LATEST,
    POPULAR,
    VIEW;

    public static ReviewExploreSort from(String value) {
        if (value == null || value.isBlank()) {
            return LATEST;
        }

        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return LATEST;
        }
    }
}