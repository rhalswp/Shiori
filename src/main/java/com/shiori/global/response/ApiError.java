package com.shiori.global.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.shiori.global.exception.ErrorCode;

import java.util.Map;

public record ApiError(
        String code,
        String message,
        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        Map<String, String> fields
) {

    public ApiError {
        fields = fields == null || fields.isEmpty()
                ? null
                : Map.copyOf(fields);
    }

    public static ApiError of(ErrorCode errorCode) {
        return new ApiError(
                errorCode.getCode(),
                errorCode.getMessage(),
                null
        );
    }

    public static ApiError of(
            ErrorCode errorCode,
            Map<String, String> fields
    ) {
        return new ApiError(
                errorCode.getCode(),
                errorCode.getMessage(),
                fields
        );
    }
}