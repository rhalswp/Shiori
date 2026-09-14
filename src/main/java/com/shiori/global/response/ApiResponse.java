package com.shiori.global.response;

import java.time.OffsetDateTime;
import java.time.ZoneId;

public record ApiResponse<T>(
        boolean success,
        T data,
        ApiError error,
        OffsetDateTime timestamp
) {

    private static final ZoneId SEOUL_ZONE = ZoneId.of("Asia/Seoul");

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(
                true,
                data,
                null,
                OffsetDateTime.now(SEOUL_ZONE)
        );
    }

    public static <T> ApiResponse<T> failure(ApiError error) {
        return new ApiResponse<>(
                false,
                null,
                error,
                OffsetDateTime.now(SEOUL_ZONE)
        );
    }
}