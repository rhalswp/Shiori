package com.shiori.global.exception;

import java.util.Map;
import java.util.Objects;

public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final Map<String, String> fields;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, null);
    }

    public BusinessException(
            ErrorCode errorCode,
            Map<String, String> fields
    ) {
        super(Objects.requireNonNull(errorCode).getMessage());
        this.errorCode = errorCode;
        this.fields = fields == null || fields.isEmpty()
                ? null
                : Map.copyOf(fields);
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public Map<String, String> getFields() {
        return fields;
    }
}