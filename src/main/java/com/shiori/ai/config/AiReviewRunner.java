package com.shiori.ai.config;

import com.shiori.ai.service.AiReviewBatchService;
import com.shiori.ai.service.AiReviewStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnProperty(
        prefix = "shiori.ai-review",
        name = "enabled",
        havingValue = "true"
)
@RequiredArgsConstructor
public class AiReviewRunner implements ApplicationRunner {

    private final AiReviewBatchService batchService;

    private final AiReviewStateService stateService;

    @Override
    public void run(ApplicationArguments args) {
        if (args.containsOption("ai-review-recover-book-id")) {
            if (args.containsOption("ai-review-retry-failed")
                    || args.containsOption("ai-review-book-id")) {
                throw new IllegalArgumentException(
                        "AI 작업 복구와 리뷰 생성은 별도로 실행해 주세요."
                );
            }

            Long bookId = readBookId(args, "ai-review-recover-book-id");

            stateService.fail(
                    bookId,
                    "이전 AI 작업 중단 후 수동 복구"
            );

            return;
        }

        boolean retryFailed = readRetryFailed(args);

        if (args.containsOption("ai-review-book-id")) {
            batchService.execute(
                    retryFailed,
                    readBookId(args, "ai-review-book-id")
            );
        } else {
            batchService.execute(retryFailed);
        }
    }

    private Long readBookId(ApplicationArguments args, String optionName) {
        List<String> values = args.getOptionValues(optionName);

        if (values == null || values.size() != 1) {
            throw invalidBookIdOption(optionName);
        }

        try {
            long bookId = Long.parseLong(values.getFirst());

            if (bookId <= 0) {
                throw invalidBookIdOption(optionName);
            }

            return bookId;
        } catch (NumberFormatException exception) {
            throw invalidBookIdOption(optionName);
        }
    }

    private IllegalArgumentException invalidBookIdOption(String optionName) {
        return new IllegalArgumentException(
                optionName + "에는 양수 도서 ID 하나를 지정해 주세요."
        );
    }

    private boolean readRetryFailed(ApplicationArguments args) {
        if (!args.containsOption("ai-review-retry-failed")) {
            return false;
        }

        List<String> values = args.getOptionValues(
                "ai-review-retry-failed"
        );

        if (values == null || values.size() != 1) {
            throw invalidRetryOption();
        }

        String value = values.getFirst();

        if (!"true".equalsIgnoreCase(value)
                && !"false".equalsIgnoreCase(value)) {
            throw invalidRetryOption();
        }

        return Boolean.parseBoolean(value);
    }

    private IllegalArgumentException invalidRetryOption() {
        return new IllegalArgumentException(
                "ai-review-retry-failed에는 true 또는 false 하나를 지정해 주세요."
        );
    }
}
