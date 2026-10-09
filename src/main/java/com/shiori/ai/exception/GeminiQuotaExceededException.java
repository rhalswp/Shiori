package com.shiori.ai.exception;

public class GeminiQuotaExceededException extends IllegalStateException {

    public GeminiQuotaExceededException() {
        super("Gemini 공통 호출 한도에 도달했습니다.");
    }
}