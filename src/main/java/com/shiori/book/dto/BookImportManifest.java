package com.shiori.book.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record BookImportManifest(
        @Min(value = 1, message = "지원하는 목록 버전은 1입니다.")
        @Max(value = 1, message = "지원하는 목록 버전은 1입니다.")
        int version,

        @NotEmpty(message = "적재할 도서 목록을 입력해 주세요.")
        List<@NotNull @Valid BookImportEntry> books
) {
}