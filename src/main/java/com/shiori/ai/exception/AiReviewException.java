package com.shiori.ai.exception;

/** 외부 응답 원문이 아닌, 코드에서 작성한 안전한 AI 처리 사유만 전달한다. */
public class AiReviewException extends IllegalStateException {

    public AiReviewException(String message) {
        super(message);
    }
}
