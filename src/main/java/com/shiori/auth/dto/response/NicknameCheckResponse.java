package com.shiori.auth.dto.response;

public record NicknameCheckResponse(
        boolean available,
        String message
) {

    public NicknameCheckResponse(boolean available) {
        this(
                available,
                available
                        ? "사용 가능합니다."
                        : "중복되는 닉네임입니다."
        );
    }
}
