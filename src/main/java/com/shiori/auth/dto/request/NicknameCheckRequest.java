package com.shiori.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NicknameCheckRequest(

        @NotBlank(message = "닉네임을 입력해 주세요.")
        @Size(
                min = 2,
                max = 20,
                message = "닉네임은 2~20자여야 합니다."
        )
        String nickname
) {
}