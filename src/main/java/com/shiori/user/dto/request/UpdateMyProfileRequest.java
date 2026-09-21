package com.shiori.user.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record UpdateMyProfileRequest(

        @Size(
                min = 2,
                max = 20,
                message = "닉네임은 2~20자여야 합니다."
        )
        String nickname,

        @Size(
                max = 100,
                message = "한 줄 소개는 100자 이하여야 합니다."
        )
        String bio,

        @Min(
                value = 1,
                message = "월간 독서 목표는 1~99권이어야 합니다."
        )
        @Max(
                value = 99,
                message = "월간 독서 목표는 1~99권이어야 합니다."
        )
        Integer monthlyGoal,

        @Size(
                min = 1,
                message = "장르를 한 개 이상 선택해야 합니다."
        )
        Set<@NotNull @Positive Long> genreIds,

        @Size(
                min = 1,
                message = "감정을 한 개 이상 선택해야 합니다."
        )
        Set<@NotNull @Positive Long> emotionIds
) {
}