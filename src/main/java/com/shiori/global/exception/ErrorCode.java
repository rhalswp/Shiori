package com.shiori.global.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

    INVALID_INPUT(
            HttpStatus.BAD_REQUEST,
            "입력값을 확인해 주세요."
    ),
    OPTIMISTIC_LOCK_CONFLICT(
            HttpStatus.CONFLICT,
            "다른 기기에서 설정이 변경되었습니다. 다시 시도해 주세요."
    ),
    PROFILE_OPTIMISTIC_LOCK_CONFLICT(
            HttpStatus.CONFLICT,
            "다른 기기에서 프로필이 변경되었습니다. 다시 시도해 주세요."
    ),
    DUPLICATE_EMAIL(
            HttpStatus.CONFLICT,
            "이미 사용 중인 이메일입니다."
    ),
    DUPLICATE_NICKNAME(
            HttpStatus.CONFLICT,
            "이미 사용 중인 닉네임입니다."
    ),
    USER_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "사용자를 찾을 수 없습니다."
    ),
    EMAIL_NOT_VERIFIED(
            HttpStatus.BAD_REQUEST,
            "이메일 인증이 필요합니다."
    ),
    INVALID_CODE(
            HttpStatus.BAD_REQUEST,
            "인증번호가 일치하지 않습니다."
    ),
    CODE_EXPIRED(
            HttpStatus.BAD_REQUEST,
            "인증번호가 만료되었습니다. 다시 요청해 주세요."
    ),
    LOGIN_FAILED(
            HttpStatus.UNAUTHORIZED,
            "이메일 또는 비밀번호가 올바르지 않습니다."
    ),
    PASSWORD_MISMATCH(
            HttpStatus.BAD_REQUEST,
            "현재 비밀번호가 일치하지 않습니다."
    ),
    SOCIAL_ACCOUNT_ONLY(
            HttpStatus.BAD_REQUEST,
            "소셜 로그인으로 가입한 계정입니다."
    ),
    UNAUTHORIZED(
            HttpStatus.UNAUTHORIZED,
            "인증이 필요합니다."
    ),
    FORBIDDEN(
            HttpStatus.FORBIDDEN,
            "접근 권한이 없습니다."
    ),
    CANNOT_FOLLOW_SELF(
            HttpStatus.BAD_REQUEST,
            "자기 자신을 팔로우할 수 없습니다."
    ),
    REVIEW_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "리뷰를 찾을 수 없습니다."
    ),
    COMMENT_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "댓글을 찾을 수 없습니다."
    ),
    SENTENCE_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "문장을 찾을 수 없습니다."
    ),
    REVIEW_IMAGE_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "삭제할 리뷰 이미지를 찾을 수 없습니다."
    ),
    BOOK_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "도서를 찾을 수 없습니다."
    ),
    ALREADY_READ(
            HttpStatus.CONFLICT,
            "이미 읽은 책입니다."
    ),
    BOOK_CHANGE_NOT_ALLOWED(
            HttpStatus.BAD_REQUEST,
            "발행된 리뷰의 도서는 변경할 수 없습니다."
    ),
    RESOURCE_DELETED(
            HttpStatus.GONE,
            "접근할 수 없는 리소스입니다."
    ),
    DUPLICATE_REVIEW(
            HttpStatus.CONFLICT,
            "이미 해당 도서에 작성한 리뷰가 있습니다."
    ),
    TOO_MANY_REQUESTS(
            HttpStatus.TOO_MANY_REQUESTS,
            "요청이 너무 많습니다. 잠시 후 다시 시도해 주세요."
    ),
    INTERNAL_ERROR(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "서버 오류가 발생했습니다."
    );

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return name();
    }

    public String getMessage() {
        return message;
    }
}
