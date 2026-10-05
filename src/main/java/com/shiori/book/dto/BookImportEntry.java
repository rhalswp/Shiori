package com.shiori.book.dto;

import jakarta.validation.constraints.NotBlank;

public record BookImportEntry(
        @NotBlank(message = "ISBN을 입력해 주세요.")
        String isbn,

        @NotBlank(message = "목록 확인용 도서 제목을 입력해 주세요.")
        String title
) {
}