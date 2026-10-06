package com.shiori.ai.support;

import com.shiori.ai.dto.response.AiReviewGenerationResponse;
import com.shiori.ai.exception.AiReviewException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Component
public class AiReviewResultValidator {

    public void validate(
            AiReviewGenerationResponse result,
            Set<Long> allowedEmotionIds
    ) {
        if (result == null || result.status() == null) {
            throw invalid("생성 결과의 상태가 없습니다.");
        }

        if (result.status() == AiReviewGenerationResponse.Status.FAILED) {
            validateFailedResult(result);
            return;
        }

        if (allowedEmotionIds == null
                || allowedEmotionIds.isEmpty()) {
            throw invalid("검증할 감정 목록이 없습니다.");
        }

        if (result.title() == null
                || result.title().isBlank()
                || length(result.title()) > 200) {
            throw invalid("리뷰 제목을 확인해 주세요.");
        }

        int contentLength = result.content() == null ? 0 : length(result.content());

        if (result.content() == null
                || result.content().isBlank()
                || contentLength < 500
                || contentLength > 800) {
            throw invalid("리뷰 본문은 500~800자여야 합니다. 현재=" + contentLength + "자");
        }

        if (result.rating() == null
                || result.rating() < 1
                || result.rating() > 10) {
            throw invalid("평점은 1~10점이어야 합니다.");
        }

        validateEmotions(result, allowedEmotionIds);
    }

    private void validateFailedResult(AiReviewGenerationResponse result) {
        if (result.title() != null
                || result.content() != null
                || result.rating() != null
                || result.emotionIds() == null
                || !result.emotionIds().isEmpty()
                || result.emotionScores() == null
                || !result.emotionScores().isEmpty()) {
            throw invalid("생성 실패 응답의 형식이 올바르지 않습니다.");
        }
    }

    private void validateEmotions(
            AiReviewGenerationResponse result,
            Set<Long> allowedEmotionIds
    ) {
        if (result.emotionIds() == null
                || result.emotionIds().isEmpty()
                || result.emotionIds().size() > 3) {
            throw invalid("선택 감정은 1~3개여야 합니다.");
        }

        Set<Long> selectedIds = new HashSet<>(
                result.emotionIds()
        );

        if (selectedIds.size() != result.emotionIds().size()
                || !allowedEmotionIds.containsAll(selectedIds)) {
            throw invalid("선택 감정 ID가 잘못되었거나 중복되었습니다.");
        }

        if (result.emotionScores() == null
                || result.emotionScores().size()
                != allowedEmotionIds.size()) {
            throw invalid("모든 감정의 점수가 필요합니다.");
        }

        Set<Long> scoreIds = new HashSet<>();

        for (AiReviewGenerationResponse.EmotionScore item
                : result.emotionScores()) {
            if (item == null
                    || !allowedEmotionIds.contains(item.emotionId())
                    || !scoreIds.add(item.emotionId())) {
                throw invalid("감정 점수 ID가 잘못되었거나 중복되었습니다.");
            }

            BigDecimal score = item.score();

            if (score == null
                    || score.compareTo(BigDecimal.ZERO) < 0
                    || score.compareTo(BigDecimal.ONE) > 0
                    || score.stripTrailingZeros().scale() > 3) {
                throw invalid("감정 점수는 소수점 이하 최대 3자리의 0~1 값이어야 합니다.");
            }
        }
    }

    private int length(String text) {
        return text.codePointCount(0, text.length());
    }

    private AiReviewException invalid(String message) {
        return new AiReviewException(message);
    }
}
