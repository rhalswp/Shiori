package com.shiori.sentence.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SentenceCreateRequest(

        @NotBlank(message = "문장을 입력해 주세요.")
        @Size(
                max = 50,
                message = "문장은 50자 이하여야 합니다."
        )
        String content,

        @NotNull(message = "도서를 선택해 주세요.")
        Long bookId
) {
}