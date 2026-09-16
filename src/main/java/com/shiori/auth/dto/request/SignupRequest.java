package com.shiori.auth.dto.request;

import com.shiori.user.entity.Gender;
import com.shiori.auth.validation.ValidBirthYear;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record SignupRequest(

        @NotBlank(message = "이메일을 입력해 주세요.")
        @Email(message = "올바른 이메일 형식이 아닙니다.")
        @Size(max = 255, message = "이메일은 255자 이하여야 합니다.")
        String email,

        @NotBlank(message = "비밀번호를 입력해 주세요.")
        @Pattern(
                regexp = "^\\s*$|^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s])\\S{8,20}$",
                message = "비밀번호는 8~20자의 영문, 숫자, 특수문자를 포함해야 합니다."
        )
        String password,

        @NotBlank(message = "닉네임을 입력해 주세요.")
        @Size(
                min = 2,
                max = 20,
                message = "닉네임은 2~20자여야 합니다."
        )
        String nickname,

        @NotNull(message = "출생연도를 입력해 주세요.")
        @ValidBirthYear
        Integer birthYear,

        @NotNull(message = "성별을 선택해 주세요.")
        Gender gender,

        @NotEmpty(message = "선호 장르를 한 개 이상 선택해 주세요.")
        Set<@NotNull @Positive Long> genreIds,

        @NotEmpty(message = "선호 감정을 한 개 이상 선택해 주세요.")
        Set<@NotNull @Positive Long> emotionIds,

        @NotNull(message = "월간 독서 목표를 입력해 주세요.")
        @Min(value = 1, message = "월간 독서 목표는 1권 이상이어야 합니다.")
        @Max(value = 99, message = "월간 독서 목표는 99권 이하여야 합니다.")
        Integer monthlyGoal
) {
}