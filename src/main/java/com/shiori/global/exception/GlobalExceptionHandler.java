package com.shiori.global.exception;

import com.shiori.global.response.ApiError;
import com.shiori.global.response.ApiResponse;
import com.shiori.user.entity.User;
import jakarta.persistence.OptimisticLockException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String USERS_EMAIL_CONSTRAINT =
            "ux_users_email";

    private static final String USERS_NICKNAME_CONSTRAINT =
            "ux_users_nickname";

    @ExceptionHandler({
            OptimisticLockException.class,
            ObjectOptimisticLockingFailureException.class
    })
    public ResponseEntity<ApiResponse<Void>>
    handleOptimisticLockingFailure(
            Exception exception
    ) {
        return createErrorResponse(
                resolveOptimisticLockErrorCode(exception),
                null
        );
    }

    private ErrorCode resolveOptimisticLockErrorCode(
            Exception exception
    ) {
        if (exception instanceof ObjectOptimisticLockingFailureException lockingException
                && User.class.equals(lockingException.getPersistentClass())) {
            return ErrorCode.PROFILE_OPTIMISTIC_LOCK_CONFLICT;
        }

        if (exception instanceof OptimisticLockException optimisticLockException
                && optimisticLockException.getEntity() instanceof User) {
            return ErrorCode.PROFILE_OPTIMISTIC_LOCK_CONFLICT;
        }

        return ErrorCode.OPTIMISTIC_LOCK_CONFLICT;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>>
    handleDataIntegrityViolationException(
            DataIntegrityViolationException exception
    ) {
        String constraintName =
                extractConstraintName(exception);

        if (USERS_EMAIL_CONSTRAINT.equals(constraintName)) {
            return createErrorResponse(
                    ErrorCode.DUPLICATE_EMAIL,
                    Map.of(
                            "email",
                            ErrorCode.DUPLICATE_EMAIL.getMessage()
                    )
            );
        }

        if (USERS_NICKNAME_CONSTRAINT.equals(
                constraintName
        )) {
            return createErrorResponse(
                    ErrorCode.DUPLICATE_NICKNAME,
                    Map.of(
                            "nickname",
                            ErrorCode.DUPLICATE_NICKNAME.getMessage()
                    )
            );
        }

        log.error(
                "처리되지 않은 데이터 무결성 예외가 발생했습니다.",
                exception
        );

        return createErrorResponse(
                ErrorCode.INTERNAL_ERROR,
                null
        );
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(
            BusinessException exception
    ) {
        return createErrorResponse(
                exception.getErrorCode(),
                exception.getFields()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValidException(
            MethodArgumentNotValidException exception
    ) {
        Map<String, String> fields = new LinkedHashMap<>();

        for (FieldError fieldError
                : exception.getBindingResult().getFieldErrors()) {
            fields.putIfAbsent(
                    fieldError.getField(),
                    getMessage(fieldError.getDefaultMessage())
            );
        }

        return createErrorResponse(ErrorCode.INVALID_INPUT, fields);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolationException(
            ConstraintViolationException exception
    ) {
        Map<String, String> fields = new LinkedHashMap<>();

        for (ConstraintViolation<?> violation
                : exception.getConstraintViolations()) {
            fields.putIfAbsent(
                    extractFieldName(violation.getPropertyPath().toString()),
                    getMessage(violation.getMessage())
            );
        }

        return createErrorResponse(ErrorCode.INVALID_INPUT, fields);
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            InvalidParameterException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleInvalidRequest(
            Exception exception
    ) {
        return createErrorResponse(ErrorCode.INVALID_INPUT, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpectedException(
            Exception exception
    ) {
        log.error("처리되지 않은 예외가 발생했습니다.", exception);

        return createErrorResponse(ErrorCode.INTERNAL_ERROR, null);
    }

    private ResponseEntity<ApiResponse<Void>> createErrorResponse(
            ErrorCode errorCode,
            Map<String, String> fields
    ) {
        ApiError error = fields == null || fields.isEmpty()
                ? ApiError.of(errorCode)
                : ApiError.of(errorCode, fields);

        return ResponseEntity
                .status(errorCode.getStatus())
                .body(ApiResponse.failure(error));
    }

    private String extractFieldName(String propertyPath) {
        int lastDotIndex = propertyPath.lastIndexOf('.');

        return lastDotIndex < 0
                ? propertyPath
                : propertyPath.substring(lastDotIndex + 1);
    }

    private String getMessage(String message) {
        return message == null
                ? "올바르지 않은 값입니다."
                : message;
    }

    private String extractConstraintName(
            DataIntegrityViolationException exception
    ) {
        Throwable cause = exception;

        while (cause != null) {
            if (cause instanceof
                    org.hibernate.exception.ConstraintViolationException
                            constraintException) {
                String constraintName =
                        constraintException.getConstraintName();

                if (constraintName != null) {
                    return constraintName;
                }
            }

            cause = cause.getCause();
        }

        String message = exception
                .getMostSpecificCause()
                .getMessage();

        if (message == null) {
            return null;
        }

        if (message.contains(USERS_EMAIL_CONSTRAINT)) {
            return USERS_EMAIL_CONSTRAINT;
        }

        if (message.contains(USERS_NICKNAME_CONSTRAINT)) {
            return USERS_NICKNAME_CONSTRAINT;
        }

        return null;
    }
}